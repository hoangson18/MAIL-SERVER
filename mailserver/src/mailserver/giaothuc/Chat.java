package mailserver.giaothuc;

import java.io.IOException;
import java.net.Socket;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import mailserver.Config;
import mailserver.CoSoDuLieu.*;
import mailserver.CoSoDuLieu.ChatStore.Tin;
import mailserver.CoSoDuLieu.GroupStore.*;
import mailserver.giaothuc.Tcp.*;
import mailserver.giaothuc.CuocGoi.*;

/**
 * NHAN TIN (server, TCP cong 5000, giu ket noi lau dai).
 *    ChatSession   xu ly lenh: MSG (rieng), ALL (chung), GMSG (nhom), GCREATE / GADD / GLEAVE (quan ly nhom)
 *    ChatHub       ai dang online, gui tin toi ho
 */
public final class Chat {
    private Chat() {}

    /** Server chat: moi client 1 ChatSession giu ket noi lau dai, xem TcpServer. */
    public static class ChatServer extends TcpServer {
        public ChatServer(UserStore users) {
            super("CHAT", Config.CONG_CHAT, socket -> new ChatSession(socket, users), "ERR Server qua tai, thu lai sau");
        }
    }

    /**
     * 1 phien chat. Giao thuc tu thiet ke, moi dong 1 lenh UTF-8:
     *
     *   Client gui                      Server tra / day xuong
     *   LOGIN ten matkhau               OK LOGIN, USERS, tin chua nhan      | ERR ly do
     *   USERS                           USERS an:1,binh:0 (1 = online)
     *   MSG den noidung                 MSG tu den luc noidung              (ca 2 ben deu nhan)
     *   ALL noidung                     MSG tu * luc noidung                (moi nguoi)
     *   HISTORY nguoi|*                 HIST tu den luc noidung ... HISTEND nguoi
     *   GCREATE a,b|- ten               GINFO id thanhvien ten, GMSG, GOPEN id
     *   GADD id a,b / GLEAVE id         GINFO + GMSG .. ADD / GGONE id
     *   GMSG id noidung                 GMSG id tu luc MSG noidung          (chi thanh vien hien tai)
     *   GHISTORY id                     GHIST ... GHISTEND id
     *   CALL id THOAI|VIDEO             CALL id tu kieu (do chuong thanh vien), CALLOK id ma (goi nhom, xem CallHub)
     *   ACCEPT id / HANGUP id           CALLOK id ma, CALLWHO id a,b (ai dang trong cuoc goi) / CALLEND id
     *   PING / QUIT                     PONG
     *   Server tu day: ONLINE ten, OFFLINE ten, NEWMAIL tu tieude, MAILSENT tieude, KICK lydo
     */
    public static class ChatSession extends Session {
        private String me;                                     // null = chua dang nhap

        public ChatSession(Socket socket, UserStore users) {
            super("CHAT", socket, users, "ERR Loi may chu");
        }

        @Override protected void ketThuc() { if (me != null) ChatHub.unregister(me, this); }
        @Override protected synchronized void gui(String dong) { super.gui(dong); }     // mo cho ChatHub goi

        void kick(String lyDo) {
            gui("KICK " + lyDo);
            dongSocket();
        }

        @Override
        protected String xuLy(String lenh, String thamSo) throws IOException {
            if (lenh.equals("QUIT")) { dangChay = false; return null; }
            if (me == null) return lenh.equals("LOGIN") ? login(thamSo) : "ERR Can LOGIN truoc";
            String[] p = thamSo.split(" ", 2);
            String dau = p[0], sau = p.length > 1 ? p[1].trim() : "";
            switch (lenh) {
                case "USERS":    return ChatHub.danhSach(users.allUsernames());
                case "MSG":      return tinRieng(UserStore.chuanHoa(dau), sau);
                case "ALL":      return tinChung(thamSo.trim());
                case "HISTORY":  return lichSu(dau.equals("*") ? "*" : UserStore.chuanHoa(dau));
                case "GCREATE":  return taoNhom(tachTen(dau), sau);
                case "GADD":     return themNguoi(so(dau), tachTen(sau));
                case "GLEAVE":   return roiNhom(so(dau));
                case "GMSG":     return tinNhom(so(dau), sau);
                case "GHISTORY": return lichSuNhom(so(dau));
                case "CALL":     return goiNhom(so(dau), sau.equals("VIDEO") ? "VIDEO" : "THOAI");
                case "ACCEPT":   return GroupStore.laThanhVien(so(dau), me) ? CallHub.vao(me, so(dau)) : "GGONE " + dau;
                case "HANGUP":   CallHub.roi(me, so(dau)); return null;
                case "PING":     return "PONG";
                default:         return "ERR Lenh khong ho tro";
            }
        }

        /** Dang nhap xong thi giao luon nhung gi da bo lo luc offline. */
        private String login(String thamSo) throws IOException {
            String[] p = thamSo.split(" ", 2);
            if (p.length < 2 || !users.authenticate(p[0], p[1])) return "ERR Sai username hoac password";
            me = UserStore.chuanHoa(p[0]);
            socket.setSoTimeout(0);                            // chat giu ket noi mai, khong tinh thoi gian im lang
            gui("OK LOGIN");
            ChatHub.register(me, this);
            gui(ChatHub.danhSach(users.allUsernames()));
            for (Tin t : ChatStore.layTinCho(me)) gui(t.dong("MSG"));
            for (Nhom n : GroupStore.nhomCua(me)) gui(n.dong());
            for (TinNhom t : GroupStore.layTinCho(me)) gui(t.dong("GMSG"));
            ChatHub.broadcast("ONLINE " + me, me);
            System.out.println("[CHAT] " + me + " online");
            return null;
        }

        // ============================== [FR10] chat rieng, chat chung ==============================

        private String tinRieng(String den, String noiDung) {
            if (noiDung.isEmpty()) return "ERR Tin nhan rong";
            if (den.equals(me) || !users.exists(den)) return "ERR Nguoi nhan khong hop le: " + den;
            Tin t = ChatStore.luu(me, den, noiDung, ChatHub.isOnline(den));
            ChatHub.sendTo(den, t.dong("MSG"));
            return t.dong("MSG");                              // gui lai cho chinh minh: client chi hien tin da qua server
        }

        private String tinChung(String noiDung) {
            if (noiDung.isEmpty()) return "ERR Tin nhan rong";
            ChatHub.broadcast(ChatStore.luu(me, "*", noiDung, true).dong("MSG"), null);
            return null;
        }

        private String lichSu(String voiAi) {
            for (Tin t : ChatStore.lichSu(me, voiAi)) gui(t.dong("HIST"));
            return "HISTEND " + voiAi;
        }

        // ============================== [FR11] nhom ==============================

        private String taoNhom(List<String> thanhVien, String ten) {
            if (ten.isEmpty()) return "ERR Cu phap: GCREATE <thanh vien|-> <ten nhom>";
            ThayDoi td = GroupStore.tao(me, ten.substring(0, Math.min(ten.length(), 50)), thanhVien);
            thongBao(td);
            return "GOPEN " + td.nhom().id();
        }

        private String themNguoi(long id, List<String> thanhVien) {
            ThayDoi td = GroupStore.them(id, me, thanhVien);
            if (td == null) return "GGONE " + id;              // minh khong o trong nhom nay
            if (td.suKien().isEmpty()) return "ERR Khong co ai moi de them (ten sai hoac da o trong nhom)";
            thongBao(td);
            return null;
        }

        private String roiNhom(long id) {
            CallHub.roi(me, id);                               // dang goi trong nhom nay thi cup may luon
            ThayDoi td = GroupStore.roi(id, me);
            if (td != null) thongBao(td);                      // chi nguoi o lai moi nhan su kien LEAVE
            return "GGONE " + id;
        }

        private String tinNhom(long id, String noiDung) {
            if (id < 0 || noiDung.isEmpty()) return "ERR Tin nhan nhom rong hoac sai cu phap";
            TinNhom t = GroupStore.dangTin(id, me, noiDung);
            if (t == null) return "GGONE " + id;
            phat(GroupStore.nhom(id).thanhVien(), t);
            return null;
        }

        private String lichSuNhom(long id) {
            if (!GroupStore.laThanhVien(id, me)) return "GGONE " + id;
            for (TinNhom t : GroupStore.lichSu(id)) gui(t.dong("GHIST"));
            return "GHISTEND " + id;
        }

        /** [FR18] */
        private String goiNhom(long id, String kieu) {
            if (!GroupStore.laThanhVien(id, me)) return "GGONE " + id;
            return CallHub.goi(me, id, kieu, GroupStore.nhom(id).thanhVien());
        }

        /** Bao cho cac thanh vien hien tai: thong tin nhom moi nhat roi toi cac su kien (NEW chi gui cho nguoi tao). */
        private void thongBao(ThayDoi td) {
            for (String ten : td.nhom().thanhVien()) ChatHub.sendTo(ten, td.nhom().dong());
            for (TinNhom sk : td.suKien()) phat(sk.loai().equals("NEW") ? List.of(me) : td.nhom().thanhVien(), sk);
        }

        /** Gui tin cho thanh vien dang online va danh dau ho da nhan; nguoi offline se nhan khi dang nhap. */
        private static void phat(List<String> thanhVien, TinNhom t) {
            List<String> daNhan = new ArrayList<>();
            for (String ten : thanhVien) if (ChatHub.sendTo(ten, t.dong("GMSG"))) daNhan.add(ten);
            GroupStore.danhDauDaNhan(t, daNhan);
        }

        // ============================== tien ich ==============================

        private static List<String> tachTen(String ds) {
            List<String> kq = new ArrayList<>(Mime.tachDiaChi(ds));
            kq.remove("-");
            return kq;
        }

        private static long so(String s) { return s.matches("\\d{1,18}") ? Long.parseLong(s) : -1; }
    }

    /** Ai dang online va cach gui tin toi ho. Nhieu thread cung dung nen phai la ConcurrentHashMap. */
    public static final class ChatHub {
        private ChatHub() {}

        private static final Map<String, ChatSession> ONLINE = new ConcurrentHashMap<>();

        /** Ghi nhan phien moi. Tai khoan dang online o noi khac thi phien cu bi da ra (KICK). */
        static void register(String ten, ChatSession phien) {
            ChatSession cu = ONLINE.put(ten, phien);
            if (cu == null) return;
            CallHub.roiHet(ten);
            cu.kick("Tai khoan dang nhap o noi khac");
        }

        static void unregister(String ten, ChatSession phien) {
            if (!ONLINE.remove(ten, phien)) return;              // da bi phien moi thay the
            CallHub.roiHet(ten);
            broadcast("OFFLINE " + ten, ten);
        }

        public static boolean isOnline(String ten) { return ONLINE.containsKey(ten); }

        /** Gui 1 dong cho 1 nguoi. Tra ve false neu nguoi do khong online. */
        public static boolean sendTo(String ten, String dong) {
            ChatSession s = ONLINE.get(ten);
            if (s != null) s.gui(dong);
            return s != null;
        }

        /** Gui cho moi nguoi dang online, tru `tru` (null = khong tru ai). */
        static void broadcast(String dong, String tru) {
            for (String ten : ONLINE.keySet()) if (!ten.equals(tru)) sendTo(ten, dong);
        }

        /** "USERS an:1,binh:0" (1 = online). */
        static String danhSach(List<String> moiNguoi) {
            return "USERS " + moiNguoi.stream().map(t -> t + ":" + (isOnline(t) ? 1 : 0)).collect(Collectors.joining(","));
        }

        /** [FR09] SMTP goi khi vua luu thu: day thong bao ngay cho nguoi nhan dang online. */
        public static void baoThuMoi(String nguoiNhan, String nguoiGui, String tieuDe) {
            sendTo(nguoiNhan, "NEWMAIL " + nguoiGui + " " + (tieuDe.isEmpty() ? "(khong tieu de)" : tieuDe));
        }
    }
}
