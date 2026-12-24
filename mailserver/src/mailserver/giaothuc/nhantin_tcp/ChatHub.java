// NHAN TIN: ai dang online, gui tin va bao thu moi toi ho
package mailserver.giaothuc.nhantin_tcp;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import mailserver.giaothuc.goi_udp.CallHub;

/** Ai dang online va cach gui tin toi ho. Nhieu thread cung dung nen phai la ConcurrentHashMap. */
public final class ChatHub {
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
