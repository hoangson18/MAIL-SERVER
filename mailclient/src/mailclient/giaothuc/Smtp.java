package mailclient.giaothuc;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;

import mailclient.Config;
import mailclient.DuLieu.*;
import mailclient.giaothuc.Tcp.*;

/**
 * SMTP - GUI THU (client, noi toi TCP cong 2525).
 *    SmtpClient    EHLO -> AUTH PLAIN -> MAIL FROM -> RCPT TO -> DATA -> noi dung -> "." -> QUIT
 *    MimeBuilder   dong goi noi dung + tep dinh kem (base64) thanh thu MIME
 */
public final class Smtp {
    private Smtp() {}

    /** Gui thu qua SMTP (cong 2525). Moi thu mo 1 ket noi rieng. */
    public static class SmtpClient {
        private final Account tk;

        public SmtpClient(Account tk) { this.tk = tk; }

        /** [FR03] EHLO -> AUTH PLAIN -> MAIL FROM -> RCPT TO (moi nguoi 1 lenh) -> DATA -> QUIT. guiLuc > 0: hen gio [FR20]. */
        public void guiThu(Draft thu, long guiLuc) throws IOException {
            try (Conn c = new Conn(tk.mayChu(), "SMTP", Config.CONG_SMTP)) {
                String khaNang = dangNhap(c);
                if (guiLuc > 0 && !khaNang.contains("FUTURERELEASE")) throw new IOException("Máy chủ này chưa hỗ trợ hẹn giờ gửi");
                c.hoi("MAIL FROM:<" + tk.ten() + ">" + (guiLuc > 0 ? " HOLDUNTIL=" + Instant.ofEpochMilli(guiLuc) : ""), "250");
                for (String nguoi : thu.nguoiNhan()) {
                    try { c.hoi("RCPT TO:<" + nguoi + ">", "250"); }
                    catch (IOException e) { throw new IOException("Không gửi được tới " + nguoi + ": " + e.getMessage(), e); }
                }
                guiNoiDung(c, "DATA", MimeBuilder.build(thu, false));
            }
        }

        /** Luu thu nhap len server, thay cho ban nhap cu neu dang sua. */
        public void luuNhap(Draft thu) throws IOException {
            try (Conn c = new Conn(tk.mayChu(), "SMTP", Config.CONG_SMTP)) {
                dangNhap(c);
                guiNoiDung(c, thu.uidNhap() == null ? "SAVE" : "SAVE " + thu.uidNhap(), MimeBuilder.build(thu, true));
            }
        }

        /** Tra ve cac kha nang server bao trong EHLO. */
        private String dangNhap(Conn c) throws IOException {
            c.cho("220");
            String khaNang = ehlo(c);
            if (tk.tls()) {
                c.batTls("STARTTLS", "220");
                khaNang = ehlo(c);
            }
            byte[] tenVaMatKhau = ("\0" + tk.ten() + "\0" + tk.matKhau()).getBytes(StandardCharsets.UTF_8);
            String maHoa = Base64.getEncoder().encodeToString(tenVaMatKhau);
            c.hoi("AUTH PLAIN " + maHoa, "235");
            return khaNang;
        }

        /** Tra loi cua EHLO co nhieu dong: "250-..." la con tiep, "250 ..." la dong cuoi. */
        private static String ehlo(Conn c) throws IOException {
            c.gui("EHLO qsmail");
            StringBuilder kq = new StringBuilder();
            String dong;
            do kq.append(dong = c.cho("250")).append('\n'); while (dong.startsWith("250-"));
            return kq.toString();
        }

        private static void guiNoiDung(Conn c, String lenh, List<String> dong) throws IOException {
            c.hoi(lenh, "354");
            c.guiNhieuDong(dong);
            c.choToiDa(Config.CHO_LUU_THU_MS);
            c.cho("250");
            try { c.hoi("QUIT", "221"); } catch (IOException e) { /* server da nhan thu (ma 250), rot mang luc nay khong sao */ }
        }
    }

    /**
     * [FR12] Dung noi dung gui sau lenh DATA / SAVE.
     *   khong co tep : header + dong trong + noi dung
     *   co tep       : MIME multipart/mixed = 1 phan van ban + moi tep 1 phan base64
     */
    static final class MimeBuilder {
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
}
