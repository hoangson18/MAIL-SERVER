// Tach 1 thu MIME thanh chu + tep dinh kem
package mailserver.csdl;

import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;

import mailserver.csdl.MailStore.Mail;
import mailserver.csdl.MailStore.Tep;

/**
 * [FR12] Phan tich noi dung nhan duoc sau lenh DATA / SAVE:
 *   thu thuong        : header (Subject, To, Cc, Bcc) + dong trong + noi dung
 *   thu co dinh kem   : multipart/mixed, moi tep la 1 phan ma hoa base64
 * Nem IllegalArgumentException neu base64 sai.
 */
public final class Mime {
    private Mime() {}

    private static final Pattern DONG_HEADER = Pattern.compile("[A-Za-z][A-Za-z0-9-]*:.*");

    /** 1 khoi = header + cac dong noi dung (ca buc thu, hoac 1 phan cua thu multipart). */
    private record Khoi(Map<String, String> header, List<String> dong) {
        String lay(String ten) { return header.getOrDefault(ten, ""); }
    }

    public static Mail phanTich(List<String> dong) {
        Khoi thu = tachKhoi(dong);
        Mail m = new Mail();
        m.nguoiNhan = thu.lay("to");
        m.cc = thu.lay("cc");
        m.bcc = thu.lay("bcc");
        m.tieuDe = cat(thu.lay("subject"), 500);

        String kieu = thu.lay("content-type");
        String ranhGioi = kieu.toLowerCase(Locale.ROOT).startsWith("multipart/") ? thamSo(kieu, "boundary") : null;
        if (ranhGioi == null || ranhGioi.isEmpty()) {
            m.noiDung = String.join("\n", thu.dong);
            return m;
        }
        List<String> phanChu = new ArrayList<>();
        for (List<String> phan : tachPhan(thu.dong, ranhGioi)) {
            Khoi k = tachKhoi(phan);
            byte[] duLieu = giaiMa(k);
            String ten = tenTep(k);
            if (ten == null) phanChu.add(new String(duLieu, StandardCharsets.UTF_8));
            else m.tep.add(new Tep(0, ten, cat(k.lay("content-type").split(";")[0].trim(), 100), duLieu.length, duLieu));
        }
        m.noiDung = String.join("\n", phanChu);
        return m;
    }

    /** Tach header va noi dung tai dong trong dau tien. Neu phan tren khong dung dang header thi coi tat ca la noi dung. */
    private static Khoi tachKhoi(List<String> dong) {
        Map<String, String> header = new HashMap<>();
        int trong = dong.indexOf("");
        String khoa = null;
        for (int i = 0; i < trong; i++) {
            String d = dong.get(i);
            if (khoa != null && (d.startsWith(" ") || d.startsWith("\t"))) {           // header bi ngat xuong dong
                header.merge(khoa, " " + d.trim(), String::concat);
            } else if (DONG_HEADER.matcher(d).matches()) {
                int haiCham = d.indexOf(':');
                khoa = d.substring(0, haiCham).toLowerCase(Locale.ROOT);
                header.put(khoa, d.substring(haiCham + 1).trim());
            } else {
                return new Khoi(Map.of(), dong);
            }
        }
        return new Khoi(header, trong < 0 ? dong : dong.subList(trong + 1, dong.size()));
    }

    /** Cat noi dung multipart theo cac dong "--ranhGioi", dung lai o "--ranhGioi--". */
    private static List<List<String>> tachPhan(List<String> dong, String ranhGioi) {
        List<List<String>> kq = new ArrayList<>();
        for (String d : dong) {
            String t = d.stripTrailing();
            if (t.equals("--" + ranhGioi + "--")) break;
            if (t.equals("--" + ranhGioi)) kq.add(new ArrayList<>());
            else if (!kq.isEmpty()) kq.get(kq.size() - 1).add(d);
        }
        return kq;
    }

    private static byte[] giaiMa(Khoi k) {
        if (k.lay("content-transfer-encoding").equalsIgnoreCase("base64"))
            return Base64.getDecoder().decode(String.join("", k.dong).replaceAll("\\s", ""));
        return String.join("\n", k.dong).getBytes(StandardCharsets.UTF_8);
    }

    /** Ten tep dinh kem; null neu phan nay la van ban. Uu tien filename*=UTF-8''... (co dau) roi filename="...". */
    private static String tenTep(Khoi k) {
        String viTri = k.lay("content-disposition"), ten = thamSo(viTri, "filename*");
        if (ten != null) ten = URLDecoder.decode(ten.replaceFirst("^.*''", "").replace("+", "%2B"), StandardCharsets.UTF_8);
        if (ten == null) ten = thamSo(viTri, "filename");
        if (ten == null) ten = thamSo(k.lay("content-type"), "name");
        if (ten == null && !viTri.toLowerCase(Locale.ROOT).startsWith("attachment")) return null;
        ten = ten == null ? "" : ten.replaceAll("^.*[/\\\\]", "").replaceAll("\\p{Cntrl}", "").trim();   // bo duong dan
        return ten.isEmpty() ? "attachment" : cat(ten, 200);
    }

    /** thamSo("multipart/mixed; boundary=\"x\"", "boundary") -> x ; null neu khong co. */
    private static String thamSo(String header, String ten) {
        Matcher m = Pattern.compile("(?i)(?:^|;)\\s*" + Pattern.quote(ten) + "\\s*=\\s*(?:\"([^\"]*)\"|([^;]*))").matcher(header);
        if (!m.find()) return null;
        return m.group(1) != null ? m.group(1) : m.group(2).trim();
    }

    private static String cat(String s, int toiDa) { return s.length() > toiDa ? s.substring(0, toiDa) : s; }

    /** "a@x, B <b@x>; c" -> tap ten dang nhap [a, b, c]. */
    public static Set<String> tachDiaChi(String header) {
        Set<String> kq = new LinkedHashSet<>();
        for (String s : header.split("[,;]")) {
            String ten = UserStore.chuanHoa(s.replaceFirst("^.*<", "").replaceFirst(">.*$", ""));
            if (!ten.isEmpty()) kq.add(ten);
        }
        return kq;
    }
}
