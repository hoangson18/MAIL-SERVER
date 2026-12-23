package mailclient.model;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

/** 1 buc thu da tai ve + cac ham doi du lieu thanh chu de hien thi. */
public class Mail implements Cloneable {
    /** Tep dinh kem cua thu da nhan; noi dung tai rieng bang lenh ATTACH <id>. */
    public record Tep(long id, long kichThuoc, String ten) {}

    public int so;                       // so thu tu trong phien POP3 (doi theo tung phien)
    public String uid = "";              // ma co dinh (UIDL), dung de xoa / danh dau dung thu
    public long kichThuoc;
    public String nguoiGui = "", nguoiNhan = "", cc = "", ngay = "", tieuDe = "", noiDung = "";
    public String bcc = "";              // chi co trong thu cua chinh minh (da gui, nhap)
    public String hopThu = "INBOX";      // INBOX | SENT | DRAFTS | TRASH | SCHEDULED
    public String hopThuCu = "";         // thu muc truoc khi vao thung rac
    public boolean coSao;
    public long anDen;                   // tam an toi luc nao (epoch ms), 0 = khong an
    public long guiLuc;                  // hen gio gui (epoch ms), 0 = khong hen
    public List<Tep> tep = new ArrayList<>();
    public String trichDoan = "";        // vai chu dau cua noi dung, hien o danh sach thu
    private String chuTimKiem;           // tao khi tim lan dau

    // ============================== doc du lieu tu server ==============================

    /** Tach ket qua lenh RETR: cac dong header, 1 dong trong, noi dung. */
    public static Mail parse(String uid, List<String> dong) {
        Mail m = new Mail();
        m.uid = uid;
        int trong = dong.indexOf("");
        if (trong < 0) trong = dong.size();
        for (String d : dong.subList(0, trong)) {
            String[] p = d.split(":", 2);
            if (p.length < 2) continue;
            String giaTri = p[1].trim();
            switch (p[0].toLowerCase(Locale.ROOT)) {
                case "from" -> m.nguoiGui = giaTri;
                case "to" -> m.nguoiNhan = giaTri;
                case "cc" -> m.cc = giaTri;
                case "bcc" -> m.bcc = giaTri;
                case "date" -> m.ngay = giaTri;
                case "subject" -> m.tieuDe = giaTri;
                case "x-mailbox" -> m.hopThu = giaTri;
                case "x-orig-mailbox" -> m.hopThuCu = giaTri;
                case "x-starred" -> m.coSao = giaTri.equals("1");
                case "x-snooze-until" -> m.anDen = Long.parseLong(giaTri);
                case "x-send-at" -> m.guiLuc = Long.parseLong(giaTri);
                case "x-attachment" -> {                                       // id;so byte;ten (da URL-encode)
                    String[] t = giaTri.split(";", 3);
                    m.tep.add(new Tep(Long.parseLong(t[0]), Long.parseLong(t[1]), URLDecoder.decode(t[2], StandardCharsets.UTF_8)));
                }
                default -> { }
            }
        }
        m.noiDung = String.join("\n", dong.subList(Math.min(trong + 1, dong.size()), dong.size())).strip();
        m.trichDoan = m.noiDung.substring(0, Math.min(300, m.noiDung.length())).replaceAll("\\s+", " ");
        return m;
    }

    /** [FR21] Ban sao cua thu nay voi trang thai moi, lay tu 1 dong XSTATE: "uid thuMuc thuMucCu sao anDen guiLuc". */
    public Mail voiTrangThai(String[] p) {
        try {
            Mail m = (Mail) clone();
            m.hopThu = p[1];
            m.hopThuCu = p[2].equals("-") ? "" : p[2];
            m.coSao = p[3].equals("1");
            m.anDen = Long.parseLong(p[4]);
            m.guiLuc = Long.parseLong(p[5]);
            return m;
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }

    // ============================== phan loai ==============================

    public boolean isInbox()     { return hopThu.equals("INBOX"); }
    public boolean isSent()      { return hopThu.equals("SENT"); }
    public boolean isDraft()     { return hopThu.equals("DRAFTS"); }
    public boolean isTrash()     { return hopThu.equals("TRASH"); }
    public boolean isScheduled() { return hopThu.equals("SCHEDULED"); }
    public boolean isSnoozed()   { return anDen > System.currentTimeMillis() && (isInbox() || isSent()); }

    /** Thu do chinh minh viet, ke ca khi da nam trong thung rac: hien "Den: ..." thay vi nguoi gui. */
    public boolean cuaMinh() { return !(isTrash() ? hopThuCu : hopThu).equals("INBOX"); }

    /** [FR08] Tim khong phan biet hoa thuong va dau: go "hop nhom" van thay "Họp nhóm". */
    public boolean khop(String tuKhoa) {
        if (chuTimKiem == null) chuTimKiem = boDau(String.join("\n", nguoiGui, nguoiNhan, cc, tieuDe, noiDung));
        return chuTimKiem.contains(boDau(tuKhoa));
    }

    public static String boDau(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT).replace('đ', 'd');
    }

    // ============================== chu hien thi ==============================

    private static final DateTimeFormatter KIEU_SERVER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public String tieuDeHien() { return tieuDe.isEmpty() ? "(không có tiêu đề)" : tieuDe; }

    /** Hom nay: "20:15"; trong nam: "24 thg 10"; nam khac: "24/10/2025". */
    public String ngayNgan() {
        LocalDateTime t = thoiGian();
        if (t == null) return ngay;
        boolean homNay = t.toLocalDate().equals(LocalDate.now()), namNay = t.getYear() == Year.now().getValue();
        return dinhDang(t, homNay ? "HH:mm" : namNay ? "d 'thg' M" : "dd/MM/yyyy");
    }

    public String ngayDai() {
        LocalDateTime t = thoiGian();
        return t == null ? ngay : dinhDang(t, "HH:mm, d 'thg' M, yyyy");
    }

    /** Moc thoi gian (epoch ms) -> "20:15" neu trong hom nay, con lai "08:00, 24 thg 12". */
    public static String gioNgay(long ms) {
        LocalDateTime t = LocalDateTime.ofInstant(Instant.ofEpochMilli(ms), ZoneId.systemDefault());
        return dinhDang(t, t.toLocalDate().equals(LocalDate.now()) ? "HH:mm" : "HH:mm, d 'thg' M");
    }

    private LocalDateTime thoiGian() {
        try { return LocalDateTime.parse(ngay, KIEU_SERVER); } catch (DateTimeParseException e) { return null; }
    }
    private static String dinhDang(LocalDateTime t, String mau) { return t.format(DateTimeFormatter.ofPattern(mau)); }

    /** "ban@mailclient.local, quoc@mailclient.local" -> "ban, quoc". */
    public static String tenNgan(String diaChi) {
        return Arrays.stream(diaChi.split("[,;\\s]+")).filter(s -> !s.isEmpty()).map(s -> s.replaceFirst("@.*", ""))
                .collect(Collectors.joining(", "));
    }

    /** 1536 -> "1.5 KB". */
    public static String coChu(long byteCount) {
        if (byteCount < 1024) return byteCount + " B";
        return byteCount < 1024 * 1024 ? String.format("%.1f KB", byteCount / 1024.0) : String.format("%.1f MB", byteCount / 1048576.0);
    }
}
