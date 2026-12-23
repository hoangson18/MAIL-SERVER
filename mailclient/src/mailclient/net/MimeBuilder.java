package mailclient.net;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

import mailclient.model.Attachment;
import mailclient.model.Draft;

/**
 * [FR12] Dung noi dung gui sau lenh DATA / SAVE.
 *   khong co tep : header + dong trong + noi dung
 *   co tep       : MIME multipart/mixed = 1 phan van ban + moi tep 1 phan base64
 */
final class MimeBuilder {
    private MimeBuilder() {}

    /** laNhap: giu nguyen nhung gi nguoi dung da go. Khi gui that thi Bcc khong duoc xuat hien trong header. */
    static List<String> build(Draft thu, boolean laNhap) {
        List<String> kq = new ArrayList<>();
        header(kq, "Subject", thu.tieuDe());
        header(kq, "To", laNhap ? thu.den() : String.join(", ", Draft.tach(thu.den())));
        header(kq, "Cc", laNhap ? thu.cc() : String.join(", ", Draft.tach(thu.cc())));
        if (laNhap) header(kq, "Bcc", thu.bcc());
        List<String> noiDung = List.of(thu.noiDung().split("\r?\n", -1));
        if (thu.tep().isEmpty()) {
            kq.add("");
            kq.addAll(noiDung);
            return kq;
        }
        String ranhGioi = "=_qsmail_" + UUID.randomUUID();
        kq.addAll(List.of("MIME-Version: 1.0", "Content-Type: multipart/mixed; boundary=\"" + ranhGioi + "\"", "",
                "--" + ranhGioi, "Content-Type: text/plain; charset=UTF-8", "Content-Transfer-Encoding: 8bit", ""));
        kq.addAll(noiDung);
        for (Attachment t : thu.tep()) {
            String ten = URLEncoder.encode(t.ten(), StandardCharsets.UTF_8).replace("+", "%20");
            kq.addAll(List.of("--" + ranhGioi, "Content-Type: application/octet-stream",
                    "Content-Disposition: attachment; filename*=UTF-8''" + ten, "Content-Transfer-Encoding: base64", ""));
            kq.addAll(List.of(Base64.getMimeEncoder().encodeToString(t.duLieu()).split("\r\n")));    // 76 ky tu / dong
        }
        kq.add("--" + ranhGioi + "--");
        return kq;
    }

    private static void header(List<String> kq, String ten, String giaTri) {
        if (!giaTri.isBlank()) kq.add(ten + ": " + giaTri.replaceAll("[\r\n]+", " "));
    }
}
