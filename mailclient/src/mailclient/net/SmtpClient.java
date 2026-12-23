package mailclient.net;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;

import mailclient.Config;
import mailclient.model.Account;
import mailclient.model.Draft;

/** Gui thu qua SMTP (cong 2525). Moi thu mo 1 ket noi rieng. */
public class SmtpClient {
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
