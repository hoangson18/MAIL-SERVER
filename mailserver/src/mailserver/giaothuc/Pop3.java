package mailserver.giaothuc;

import java.net.Socket;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import mailserver.Config;
import mailserver.CoSoDuLieu.*;
import mailserver.CoSoDuLieu.MailStore.Mail;
import mailserver.giaothuc.Tcp.*;

/**
 * POP3 - NHAN THU, TAI KHOAN (server, TCP cong 1100).
 *    3 trang thai: AUTHORIZATION (USER, PASS) -> TRANSACTION (LIST, UIDL, RETR, DELE...) -> UPDATE (QUIT: luc nay moi xoa that)
 */
public final class Pop3 {
    private Pop3() {}

    /** Server POP3 (nhan thu): moi client 1 Pop3Session, xem TcpServer. */
    public static class Pop3Server extends TcpServer {
        public Pop3Server(UserStore users) {
            super("POP3", Config.CONG_POP3, socket -> new Pop3Session(socket, users), "-ERR Server qua tai, thu lai sau");
        }
    }

    /**
     * 1 phien POP3 (RFC 1939), 3 trang thai:
     *   AUTHORIZATION (USER, PASS)  ->  TRANSACTION (STAT, LIST, UIDL, RETR, TOP, DELE, RSET)  ->  UPDATE (QUIT, luc nay moi xoa that)
     * Lenh them truoc khi dang nhap: REG, FORGOT, CHPASS.
     * Lenh them sau khi dang nhap (uid = id thu trong CSDL, co tac dung ngay):
     *   XSTATE  XSTAR uid 0|1  XSNOOZE uid ms  XMOVE uid INBOX|TRASH|DRAFTS  XRESTORE uid  XEMPTYTRASH  ATTACH id
     */
    public static class Pop3Session extends Session {
        /** Cac hop thu dang mo: 1 tai khoan chi duoc 1 phien POP3 cung luc. */
        private static final Set<String> LOCKED = ConcurrentHashMap.newKeySet();

        private enum TrangThai { AUTHORIZATION, TRANSACTION, UPDATE }

        private TrangThai trangThai = TrangThai.AUTHORIZATION;
        private String username;                             // tu lenh USER
        private boolean daKhoa;                              // phien nay dang giu khoa trong LOCKED
        private List<Mail> thu = List.of();                  // danh sach thu chup luc dang nhap
        private final Set<Integer> choXoa = new HashSet<>(); // chi so cac thu da DELE

        public Pop3Session(Socket socket, UserStore users) {
            super("POP3", socket, users, "-ERR Loi may chu, thu lai sau");
        }

        @Override protected String loiChao() { return "+OK POP3 server ready"; }

        /** Luon nha khoa, ke ca khi client rot mang. */
        @Override protected void ketThuc() {
            if (daKhoa) LOCKED.remove(username);
            daKhoa = false;
        }

        @Override
        protected String xuLy(String lenh, String thamSo) {
            String[] p = thamSo.trim().split("\\s+");
            boolean chuaDangNhap = trangThai == TrangThai.AUTHORIZATION;
            try {
                return switch (lenh) {
                    case "NOOP" -> "+OK";
                    case "QUIT" -> quit();
                    case "CHPASS" -> p.length != 3 ? "-ERR Sai cu phap. Dung: CHPASS <username> <mat khau cu> <mat khau moi>"
                            : ketQua(users.doiMatKhau(p[0], p[1], p[2]), "Doi mat khau thanh cong");              // [FR15]
                    case "REG", "FORGOT", "USER", "PASS" -> chuaDangNhap ? truocDangNhap(lenh, thamSo.trim(), p)
                            : "-ERR Lenh nay chi dung truoc khi dang nhap";
                    default -> chuaDangNhap ? "-ERR Can dang nhap (USER/PASS) truoc" : trongHopThu(lenh, thamSo.trim(), p);
                };
            } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
                return "-ERR Sai cu phap lenh " + lenh;
            }
        }

        /** Doi kieu tra loi cua UserStore (null = thanh cong) thanh dong POP3. */
        private static String ketQua(String loi, String thanhCong) { return loi == null ? "+OK " + thanhCong : "-ERR " + loi; }
        private static String ketQua(boolean duoc) { return duoc ? "+OK" : "-ERR Khong tim thay thu"; }

        // ============================== AUTHORIZATION ==============================

        private String truocDangNhap(String lenh, String thamSo, String[] p) {
            switch (lenh) {
                case "REG":                                                                                        // [FR01]
                    return p.length != 2 ? "-ERR Sai cu phap. Dung: REG <username> <password>"
                            : ketQua(users.register(p[0], p[1]), "Tai khoan da duoc tao thanh cong");
                case "FORGOT":                                                                                     // [FR14]
                    if (quaInternet) return "-ERR Chi cap lai duoc mat khau khi o cung mang voi may chu";       // khong thi nguoi la chiem duoc tai khoan
                    return thamSo.isEmpty() ? "-ERR Thieu username"
                            : ketQua(users.datLaiMatKhau(thamSo, UserStore.MAT_KHAU_CAP_LAI),
                                     "Mat khau da duoc cap lai la: " + UserStore.MAT_KHAU_CAP_LAI);
                case "USER":
                    if (thamSo.isEmpty()) return "-ERR Thieu username";
                    username = UserStore.chuanHoa(thamSo);
                    return "+OK User accepted, gui PASS";
                default:
                    return pass(thamSo);
            }
        }

        /** [FR02] Dung mat khau thi khoa hop thu va chup danh sach thu. */
        private String pass(String matKhau) {
            if (username == null) return "-ERR Can gui USER truoc";
            String ten = username;
            username = null;                                    // sai thi phai gui lai USER
            if (!users.authenticate(ten, matKhau)) return "-ERR Sai username hoac password";
            if (!LOCKED.add(ten)) return "-ERR [IN-USE] Mailbox dang duoc phien khac su dung";
            username = ten;
            daKhoa = true;
            thu = MailStore.list(ten);
            trangThai = TrangThai.TRANSACTION;
            return "+OK Dang nhap thanh cong, " + thu.size() + " thu trong hop";
        }

        // ============================== TRANSACTION ==============================

        private String trongHopThu(String lenh, String thamSo, String[] p) {
            return switch (lenh) {
                case "STAT" -> "+OK " + conLai().size() + " " + conLai().stream().mapToLong(i -> thu.get(i).size()).sum();
                case "LIST" -> lietKe(thamSo, m -> String.valueOf(m.size()));
                case "UIDL" -> lietKe(thamSo, m -> String.valueOf(m.id));                     // uid khong doi giua cac phien
                case "RETR" -> {
                    Mail m = thu.get(chiSo(p[0]));
                    gui("+OK " + m.size() + " octets");
                    guiNhieuDong(m.render());
                    yield null;
                }
                case "TOP" -> top(thu.get(chiSo(p[0])), p.length > 1 ? Integer.parseInt(p[1]) : 0);
                case "DELE" -> { choXoa.add(chiSo(p[0])); yield "+OK Thu " + p[0] + " duoc danh dau xoa"; }
                case "RSET" -> { choXoa.clear(); yield "+OK"; }

                case "XSTATE" -> xstate();                                                                        // [FR21]
                case "XSTAR" -> ketQua(MailStore.ganSao(username, Long.parseLong(p[0]), p[1].equals("1")));       // [FR16]
                case "XSNOOZE" -> ketQua(MailStore.tamAn(username, Long.parseLong(p[0]), Long.parseLong(p[1])));
                case "XMOVE" -> Set.of("INBOX", "TRASH", "DRAFTS").contains(p[1].toUpperCase(Locale.ROOT))
                        ? ketQua(MailStore.chuyen(username, Long.parseLong(p[0]), p[1].toUpperCase(Locale.ROOT)))
                        : "-ERR Chi chuyen duoc sang INBOX, TRASH, DRAFTS";
                case "XRESTORE" -> ketQua(MailStore.khoiPhuc(username, Long.parseLong(p[0])));
                case "XEMPTYTRASH" -> "+OK Da xoa " + MailStore.donThungRac(username) + " thu";
                case "ATTACH" -> attach(Long.parseLong(p[0]));                                                    // [FR12]
                default -> "-ERR Lenh khong duoc ho tro";
            };
        }

        /** Chi so (tu 0) cua cac thu chua bi DELE. */
        private List<Integer> conLai() {
            List<Integer> kq = new ArrayList<>();
            for (int i = 0; i < thu.size(); i++) if (!choXoa.contains(i)) kq.add(i);
            return kq;
        }

        /** So thu tu client gui len (tu 1) -> chi so (tu 0). Sai hoac da DELE thi coi nhu loi cu phap. */
        private int chiSo(String so) {
            int i = Integer.parseInt(so) - 1;
            if (i < 0 || i >= thu.size() || choXoa.contains(i)) throw new NumberFormatException();
            return i;
        }

        /** LIST / UIDL: khong tham so thi liet ke het (nhieu dong), co so thu tu thi tra 1 dong. */
        private String lietKe(String thamSo, java.util.function.Function<Mail, String> cot) {
            if (!thamSo.isEmpty()) return "+OK " + thamSo + " " + cot.apply(thu.get(chiSo(thamSo)));
            StringBuilder sb = new StringBuilder("+OK " + conLai().size() + " thu\r\n");
            for (int i : conLai()) sb.append(i + 1).append(' ').append(cot.apply(thu.get(i))).append("\r\n");
            return sb + ".";
        }

        /** TOP so n: header va n dong dau cua noi dung. */
        private String top(Mail m, int soDong) {
            if (soDong < 0) return "-ERR Sai cu phap lenh TOP";
            String[] phan = m.render().split("\n\n", 2);
            List<String> noiDung = List.of(phan[1].split("\n", -1));
            gui("+OK");
            guiNhieuDong(phan[0] + "\n\n" + String.join("\n", noiDung.subList(0, Math.min(soDong, noiDung.size()))));
            return null;
        }

        /** Trang thai moi thu, 1 dong/thu: uid thuMuc thuMucCu|- sao anDen guiLuc. Client nho no ma khong phai RETR lai thu cu. */
        private String xstate() {
            StringBuilder sb = new StringBuilder("+OK\r\n");
            for (int i : conLai()) {
                Mail m = thu.get(i);
                sb.append(m.id).append(' ').append(m.hopThu).append(' ').append(m.hopThuCu == null ? "-" : m.hopThuCu).append(' ')
                  .append(m.coSao ? 1 : 0).append(' ').append(m.anDen).append(' ').append(m.guiLuc).append("\r\n");
            }
            return sb + ".";
        }

        /** ATTACH id: +OK so_byte, roi noi dung base64 moi dong 76 ky tu, ket thuc bang ".". */
        private String attach(long tepId) {
            MailStore.Tep t = MailStore.layTep(username, tepId);
            if (t == null) return "-ERR Khong tim thay tep dinh kem";
            gui("+OK " + t.duLieu().length);
            guiNhieuDong(Base64.getMimeEncoder(76, new byte[]{'\n'}).encodeToString(t.duLieu()));
            return null;
        }

        // ============================== UPDATE ==============================

        /** Chi QUIT dung cach moi xoa that; rot mang giua chung thi thu van con. Nha khoa truoc khi chao tam biet. */
        private String quit() {
            trangThai = TrangThai.UPDATE;
            for (int i : choXoa) MailStore.delete(username, thu.get(i).id);
            ketThuc();
            dangChay = false;
            return "+OK Bye";
        }
    }
}
