package mailclient.giaothuc;

import java.io.IOException;
import java.util.*;

import mailclient.Config;
import mailclient.DuLieu.*;
import mailclient.giaothuc.Tcp.*;

/**
 * POP3 - NHAN THU, TAI KHOAN (client, noi toi TCP cong 1100).
 *    Tai thu: USER, PASS -> LIST, UIDL, XSTATE -> RETR nhung thu chua co -> QUIT. Dang ky, quen va doi mat khau cung o day
 */
public final class Pop3 {
    private Pop3() {}

    /**
     * Nhan thu qua POP3 (cong 1100). Moi thao tac = 1 phien: USER, PASS, cac lenh, QUIT.
     * Cac ham deu synchronized vi server chi cho moi tai khoan mo 1 phien cung luc.
     */
    public static class Pop3Client {
        private final Account tk;

        public Pop3Client(Account tk) { this.tk = tk; }

        /** [FR02] Hop thu dang bi may khac dung ([IN-USE]) thi thu lai moi 0,4 giay, toi da 10 giay. */
        private Conn dangNhap() throws IOException {
            for (int lan = 1; ; lan++) {
                Conn c = moKetNoi(tk);
                try {
                    c.hoi("USER " + tk.ten(), "+OK");
                    c.hoi("PASS " + tk.matKhau(), "+OK");
                    return c;
                } catch (IOException e) {
                    c.close();
                    if (lan == 25 || !String.valueOf(e.getMessage()).contains("IN-USE")) throw e;
                    try { Thread.sleep(400); } catch (InterruptedException ngat) { throw new IOException("Bị ngắt", ngat); }
                }
            }
        }

        private static Conn moKetNoi(Account tk) throws IOException {
            Conn c = new Conn(tk.mayChu(), "POP3", Config.CONG_POP3);
            try {
                c.cho("+OK");
                if (tk.tls()) c.batTls("STLS", "+OK");
                return c;
            } catch (IOException e) {
                c.close();
                throw e;
            }
        }

        // ============================== doc thu ==============================

        /** [FR05][FR21] LIST, UIDL, XSTATE roi chi RETR nhung thu chua co trong `daCo` (uid -> thu da tai). Cu truoc, moi sau. */
        public synchronized List<Mail> taiThu(Map<String, Mail> daCo) throws IOException {
            try (Conn c = dangNhap()) {
                Map<String, String[]> kichThuoc = bang(c, "LIST"), uid = bang(c, "UIDL"), trangThai = Map.of();
                try { trangThai = bang(c, "XSTATE"); } catch (IOException e) { /* server cu chua co XSTATE: RETR tat ca */ }
                Map<String, Mail> kq = new LinkedHashMap<>();                    // so thu tu -> thu (null = phai tai)
                List<String> canTai = new ArrayList<>();
                for (String[] dong : uid.values()) {
                    String[] tt = trangThai.get(dong[1]);
                    Mail cu = daCo.get(dong[1]);
                    boolean dungLai = cu != null && tt != null && cu.guiLuc == Long.parseLong(tt[5]);     // thu hen gio vua gui thi tai lai
                    kq.put(dong[0], dungLai ? cu.voiTrangThai(tt) : null);
                    if (!dungLai) canTai.add(dong[0]);
                }
                Iterator<List<String>> noiDung = c.hoiLienTiep(canTai.stream().map(so -> "RETR " + so).toList()).iterator();
                for (String so : canTai) kq.put(so, Mail.parse(uid.get(so)[1], noiDung.next()));
                kq.forEach((so, m) -> {
                    m.so = Integer.parseInt(so);
                    m.kichThuoc = Long.parseLong(kichThuoc.get(so)[1]);
                });
                c.hoi("QUIT", "+OK");
                return new ArrayList<>(kq.values());
            }
        }

        /** Ket qua nhieu dong, moi dong "khoa cot2 cot3..." -> map theo cot dau. */
        private static Map<String, String[]> bang(Conn c, String lenh) throws IOException {
            Map<String, String[]> kq = new LinkedHashMap<>();
            for (String d : c.hoiNhieuDong(lenh)) {
                String[] cot = d.split(" ");
                kq.put(cot[0], cot);
            }
            return kq;
        }

        /** [FR12] Tai noi dung 1 tep dinh kem (server gui base64). */
        public synchronized byte[] taiTep(long id) throws IOException {
            try (Conn c = dangNhap()) {
                String base64 = String.join("", c.hoiNhieuDong("ATTACH " + id));
                c.hoi("QUIT", "+OK");
                return Base64.getDecoder().decode(base64);
            }
        }

        // ============================== doi trang thai, xoa ==============================

        /** [FR16] Chay cac lenh mo rong (XSTAR, XSNOOZE, XMOVE, XRESTORE, XEMPTYTRASH) trong 1 phien. */
        public synchronized void lenh(String... cacLenh) throws IOException {
            try (Conn c = dangNhap()) {
                for (String l : cacLenh) c.hoi(l, "+OK");
                c.hoi("QUIT", "+OK");
            }
        }

        /** [FR07] Xoa vinh vien theo uid: tim so thu tu cua thu trong phien nay, DELE roi QUIT. */
        public synchronized void xoaThu(String uid) throws IOException {
            try (Conn c = dangNhap()) {
                for (String[] dong : bang(c, "UIDL").values()) if (dong[1].equals(uid)) c.hoi("DELE " + dong[0], "+OK");
                c.hoi("QUIT", "+OK");                                   // toi luc nay server moi xoa that
            }
        }

        // ============================== tai khoan (khong can dang nhap) ==============================

        /** [FR01] */
        public static void dangKy(Account tk) throws IOException { lenhLe(tk, "REG " + tk.ten() + " " + tk.matKhau()); }

        /** [FR14] Server dat lai mat khau thanh Admin123. */
        public static void quenMatKhau(Account tk) throws IOException { lenhLe(tk, "FORGOT " + tk.ten()); }

        /** [FR15] */
        public static void doiMatKhau(Account tk, String cu, String moi) throws IOException {
            lenhLe(tk, "CHPASS " + tk.ten() + " " + cu + " " + moi);
        }

        private static void lenhLe(Account tk, String lenh) throws IOException {
            try (Conn c = moKetNoi(tk)) {
                c.hoi(lenh, "+OK");
                c.hoi("QUIT", "+OK");
            }
        }
    }
}
