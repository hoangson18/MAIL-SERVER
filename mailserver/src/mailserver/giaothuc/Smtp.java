package mailserver.giaothuc;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.regex.*;
import java.util.stream.Collectors;
import javax.net.ssl.SSLSocket;

import mailserver.Config;
import mailserver.CoSoDuLieu.*;
import mailserver.CoSoDuLieu.MailStore.Mail;
import mailserver.giaothuc.Tcp.*;
import mailserver.giaothuc.Chat.*;

/**
 * SMTP - GUI THU (server, TCP cong 2525).
 *    Thu tu lenh: EHLO -> AUTH PLAIN -> MAIL FROM -> RCPT TO (moi nguoi nhan 1 lan) -> DATA -> noi dung -> dong "." -> QUIT
 *    SmtpSession     xu ly tung lenh, luu thu vao CSDL
 *    DelayedSender   thu hen gio: 5 giay tim 1 lan, den gio thi giao
 */
public final class Smtp {
    private Smtp() {}

    /** Server SMTP (gui thu): moi client 1 SmtpSession, xem TcpServer. */
    public static class SmtpServer extends TcpServer {
        public SmtpServer(UserStore users) {
            super("SMTP", Config.CONG_SMTP, socket -> new SmtpSession(socket, users), "421 Server qua tai, thu lai sau");
        }
    }

    /**
     * 1 phien SMTP (RFC 5321). Thu tu lenh khi gui thu:
     *   EHLO -> AUTH PLAIN -> MAIL FROM -> RCPT TO (nhieu lan) -> DATA -> noi dung -> "." -> QUIT
     * Lenh them: SAVE [id] luu thu nhap;  MAIL FROM:<x> HOLDUNTIL=<gio UTC> hen gio gui (RFC 4865).
     */
    public static class SmtpSession extends Session {
        private String nguoiDung;                                            // da AUTH thanh cong (null = chua)
        private String mailFrom;                                             // null = chua co lenh MAIL FROM
        private final Set<String> nguoiNhan = new LinkedHashSet<>();         // ten dang nhap, da kiem tra o RCPT TO
        private long guiLuc;                                                 // hen gio gui, 0 = gui ngay

        public SmtpSession(Socket socket, UserStore users) {
            super("SMTP", socket, users, "451 Loi may chu, thu lai sau");
        }

        /** Thu bi tu choi; message chinh la dong tra loi SMTP. */
        private static class TuChoi extends Exception {
            private static final long serialVersionUID = 1L;
            TuChoi(String traLoi) { super(traLoi); }
        }

        @Override protected String loiChao() { return "220 " + Config.TEN_MIEN + " SMTP Service Ready"; }

        @Override
        protected String xuLy(String lenh, String thamSo) throws IOException {
            return switch (lenh) {
                case "HELO" -> "250 " + Config.TEN_MIEN + " xin chao " + (thamSo.isEmpty() ? "ban" : thamSo);
                case "EHLO" -> "250-" + Config.TEN_MIEN + " xin chao\r\n250-FUTURERELEASE\r\n"
                        + (Tls.sanSang() && !(socket instanceof SSLSocket) ? "250-STARTTLS\r\n" : "") + "250 AUTH PLAIN";
                case "AUTH" -> auth(thamSo);
                case "MAIL" -> mail(thamSo);
                case "RCPT" -> rcpt(thamSo);
                case "DATA" -> data();
                case "SAVE" -> save(thamSo);
                case "RSET" -> { lamLai(); yield "250 OK"; }
                case "NOOP" -> "250 OK";
                case "QUIT" -> { dangChay = false; yield "221 Bye"; }
                default -> "500 Lenh khong duoc ho tro";
            };
        }

        private void lamLai() {
            mailFrom = null;
            nguoiNhan.clear();
            guiLuc = 0;
        }

        // ============================== tung lenh ==============================

        /** AUTH PLAIN base64(\0 user \0 matkhau), hoac gui chuoi base64 o dong sau khi nhan ma 334. */
        private String auth(String thamSo) throws IOException {
            String[] p = thamSo.split("\\s+", 2);
            if (!p[0].equalsIgnoreCase("PLAIN")) return "504 Chi ho tro AUTH PLAIN";
            String maHoa = p.length > 1 ? p[1] : null;
            if (maHoa == null) {
                gui("334 ");
                maHoa = vao.readLine();
                if (maHoa == null) throw new EOFException("client ngat khi dang AUTH");
            }
            try {
                String[] f = new String(Base64.getDecoder().decode(maHoa.trim()), StandardCharsets.UTF_8).split("\0", -1);
                if (f.length == 3 && users.authenticate(f[1], f[2])) {
                    nguoiDung = UserStore.chuanHoa(f[1]);
                    return "235 Xac thuc thanh cong";
                }
            } catch (IllegalArgumentException e) { /* base64 sai -> 535 */ }
            return "535 Sai username hoac password";
        }

        /** Nguoi gui phai trung tai khoan da AUTH, neu khong thi ai cung mao danh duoc (553). */
        private String mail(String thamSo) {
            if (nguoiDung == null) return "530 Can AUTH truoc khi gui thu";
            String diaChiGui = tachDiaChi(thamSo);
            if (diaChiGui == null) return "501 Syntax error trong MAIL FROM";
            if (!UserStore.chuanHoa(diaChiGui).equals(nguoiDung)) return "553 Dia chi nguoi gui khong khop tai khoan da dang nhap";
            lamLai();
            Matcher hen = Pattern.compile("(?i)HOLDUNTIL=(\\S+)").matcher(thamSo);       // [FR20]
            if (hen.find()) {
                try { guiLuc = Instant.parse(hen.group(1)).toEpochMilli(); }
                catch (DateTimeParseException e) { return "501 HOLDUNTIL phai co dang 2026-12-31T08:00:00Z"; }
            }
            mailFrom = diaChiDayDu(nguoiDung);
            return "250 OK";
        }

        private String rcpt(String thamSo) {
            if (mailFrom == null) return "503 Can MAIL FROM truoc";
            String nhan = tachDiaChi(thamSo);
            if (nhan == null) return "501 Syntax error trong RCPT TO";
            int aCong = nhan.indexOf('@');
            if (aCong >= 0 && !nhan.substring(aCong + 1).equalsIgnoreCase(Config.TEN_MIEN))
                return "550 Khong ho tro gui ra ngoai domain " + Config.TEN_MIEN;          // [FR13]
            if (!users.exists(nhan)) return "550 Khong ton tai user: " + nhan;
            nguoiNhan.add(UserStore.chuanHoa(nhan));
            return "250 OK";
        }

        private String data() throws IOException {
            if (mailFrom == null || nguoiNhan.isEmpty()) return "503 Can MAIL FROM va RCPT TO truoc DATA";
            try {
                Mail m = nhanThu("354 Nhap noi dung, ket thuc bang dong chi co dau '.'");
                chiaNguoiNhan(m);
                m.guiLuc = guiLuc;
                if (guiLuc > System.currentTimeMillis()) {
                    MailStore.henGio(nguoiDung, m);
                    return "250 OK: Se gui luc " + Instant.ofEpochMilli(guiLuc);
                }
                MailStore.guiThu(nguoiDung, m, nguoiNhan);
                System.out.println("[SMTP] Da luu thu " + mailFrom + " -> " + nguoiNhan + ", " + m.tep.size() + " tep dinh kem");
                for (String ten : nguoiNhan) ChatHub.baoThuMoi(ten, mailFrom, m.tieuDe);  // [FR09]
                return "250 OK: Message accepted";
            } catch (TuChoi e) {
                return e.getMessage();
            } finally {
                lamLai();
            }
        }

        /** SAVE [id]: luu nhap, thay cho ban nhap cu neu co id. */
        private String save(String thamSo) throws IOException {
            if (nguoiDung == null) return "530 Can AUTH truoc khi luu thu nhap";
            long idCu = thamSo.trim().matches("\\d{1,18}") ? Long.parseLong(thamSo.trim()) : 0;
            try {
                Mail m = nhanThu("354 Nhap noi dung thu nhap, ket thuc bang dong chi co dau '.'");
                return "250 OK " + MailStore.luuNhap(nguoiDung, idCu, m);
            } catch (TuChoi e) {
                return e.getMessage();
            }
        }

        // ============================== doc noi dung thu ==============================

        /** Moi client gui noi dung, doc toi dong "." roi phan tich MIME. */
        private Mail nhanThu(String loiMoi) throws IOException, TuChoi {
            gui(loiMoi);
            List<String> dong = new ArrayList<>();
            long tong = 0;
            String d;
            while ((d = vao.readLine()) != null && !d.equals(".")) {
                tong += d.length() + 1;
                if (tong <= Config.DU_LIEU_TOI_DA) dong.add(d.startsWith("..") ? d.substring(1) : d);   // bo dot-stuffing
            }
            if (d == null) throw new EOFException("client ngat giua chung, bo thu dang nhan do");
            if (tong > Config.DU_LIEU_TOI_DA) throw new TuChoi("552 Thu qua lon");
            Mail m;
            try { m = Mime.phanTich(dong); }
            catch (IllegalArgumentException e) { throw new TuChoi("554 Thu khong hop le (MIME/base64 sai)"); }

            if (m.noiDung.getBytes(StandardCharsets.UTF_8).length > Config.VAN_BAN_TOI_DA)
                throw new TuChoi("552 Noi dung thu qua lon (toi da " + Config.VAN_BAN_TOI_DA / 1_000_000 + "MB)");
            if (m.tep.stream().mapToLong(MailStore.Tep::kichThuoc).sum() > Config.TEP_TOI_DA)
                throw new TuChoi("552 Tep dinh kem qua lon (toi da " + Config.TEP_TOI_DA / 1_000_000 + "MB)");
            m.nguoiGui = diaChiDayDu(nguoiDung);
            return m;
        }

        /** To / Cc lay theo header nhung chi giu nguoi that su co RCPT TO; nguoi con lai la Bcc. */
        private void chiaNguoiNhan(Mail m) {
            Set<String> to = Mime.tachDiaChi(m.nguoiNhan), cc = Mime.tachDiaChi(m.cc);
            to.retainAll(nguoiNhan);
            cc.retainAll(nguoiNhan);
            cc.removeAll(to);
            if (to.isEmpty() && cc.isEmpty()) to.addAll(nguoiNhan);        // go tay bang telnet, khong co header To
            Set<String> bcc = new LinkedHashSet<>(nguoiNhan);
            bcc.removeAll(to);
            bcc.removeAll(cc);
            m.nguoiNhan = ghep(to);
            m.cc = ghep(cc);
            m.bcc = ghep(bcc);
        }

        private static String ghep(Set<String> ten) {
            return ten.stream().map(SmtpSession::diaChiDayDu).collect(Collectors.joining(", "));
        }

        private static String diaChiDayDu(String ten) { return ten + "@" + Config.TEN_MIEN; }

        /** "FROM:<a@x>" hoac "TO: a" -> dia chi; null neu sai cu phap. */
        private static String tachDiaChi(String thamSo) {
            Matcher m = Pattern.compile("<\\s*([^<>]+?)\\s*>|:\\s*([^<>\\s]+)").matcher(thamSo);
            return !m.find() ? null : m.group(1) != null ? m.group(1) : m.group(2);
        }
    }

    /** [FR20] Thread gui thu hen gio: cu 5 giay tim cac thu da den gio trong hop SCHEDULED va giao cho nguoi nhan. */
    public static class DelayedSender implements Runnable {
        @Override
        public void run() {
            while (true) {
                try {
                    Thread.sleep(5000);
                    for (Mail m : MailStore.thuDenHen()) gui(m);
                } catch (DbException e) {
                    System.err.println("[HEN GIO] Loi CSDL: " + e.getMessage());
                } catch (InterruptedException e) {
                    return;                                     // server dang tat
                }
            }
        }

        private void gui(Mail m) {
            Set<String> nguoiNhan = Mime.tachDiaChi(m.nguoiNhan + "," + m.cc + "," + m.bcc);
            if (!MailStore.giaoThuHen(m, nguoiNhan)) return;    // nguoi dung vua huy hen
            System.out.println("[HEN GIO] Da gui thu #" + m.id + " cua " + m.nguoiGui + " -> " + nguoiNhan);
            for (String ten : nguoiNhan) ChatHub.baoThuMoi(ten, m.nguoiGui, m.tieuDe);
            ChatHub.sendTo(UserStore.chuanHoa(m.nguoiGui), "MAILSENT " + m.tieuDe);
        }
    }
}
