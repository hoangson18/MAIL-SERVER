package mailserver.chat;

import java.io.IOException;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * [FR18] Cac cuoc goi thoai dang dien ra.
 *   Bao hieu (moi goi, nhan, ket thuc) di qua kenh chat TCP vi khong duoc phep mat.
 *   Am thanh di qua UDP (UdpServer) vi can nhanh, mat vai goi thi nghe van duoc; client o mang khac thi qua TCP (VoiceSession).
 * A: CALL B -> B nhan "CALL A" -> B: ACCEPT -> ca hai nhan "CALLOK <ben kia> <ma>" -> gui am thanh kem ma do.
 */
public final class CallHub {
    private CallHub() {}

    /** Cach dua tieng ve cho 1 dau day: goi UDP hoac ket noi TCP. */
    public interface DuongVe { void gui(byte[] tieng) throws IOException; }

    /** 1 dau day. `ma` ngau nhien 64 bit: am thanh phai mang dung ma nay moi duoc chuyen tiep. */
    private static final class DauDay {
        final String ten;
        final long ma = NGAU_NHIEN.nextLong();
        final boolean nguoiGoi;
        DauDay benKia;
        volatile DuongVe duongVe;                          // biet duoc sau goi am thanh dau tien
        DauDay(String ten, boolean nguoiGoi) { this.ten = ten; this.nguoiGoi = nguoiGoi; }
    }

    private static final SecureRandom NGAU_NHIEN = new SecureRandom();
    private static final Map<String, DauDay> THEO_TEN = new ConcurrentHashMap<>();
    private static final Map<Long, DauDay> THEO_MA = new ConcurrentHashMap<>();        // chi gom cuoc goi da duoc nhan

    static synchronized String goi(String tu, String den) {
        if (tu.equals(den) || !ChatHub.isOnline(den)) return "CALLEND " + den + " khong online";
        if (THEO_TEN.containsKey(tu) || THEO_TEN.containsKey(den)) return "CALLEND " + den + " dang ban";
        DauDay a = new DauDay(tu, true), b = new DauDay(den, false);
        a.benKia = b;
        b.benKia = a;
        THEO_TEN.put(tu, a);
        THEO_TEN.put(den, b);
        ChatHub.sendTo(den, "CALL " + tu);
        return null;
    }

    static synchronized String nhan(String ten) {
        DauDay b = THEO_TEN.get(ten);
        if (b == null || b.nguoiGoi) return "ERR Khong co cuoc goi nao";
        for (DauDay d : List.of(b, b.benKia)) {
            THEO_MA.put(d.ma, d);
            ChatHub.sendTo(d.ten, "CALLOK " + d.benKia.ten + " " + d.ma);
        }
        return null;
    }

    /** Tu choi, cup may hoac rot mang deu di qua day. */
    static synchronized void ketThuc(String ten) {
        DauDay a = THEO_TEN.remove(ten);
        if (a == null) return;
        THEO_TEN.remove(a.benKia.ten);
        THEO_MA.remove(a.ma);
        THEO_MA.remove(a.benKia.ma);
        ChatHub.sendTo(a.benKia.ten, "CALLEND " + ten);
    }

    /** 1 goi tieng cua dau day mang `ma`: chuyen cho ben kia, dong thoi nho `duongVe` de lat nua dua tieng ben kia ve. */
    public static void chuyenTieng(long ma, byte[] tieng, DuongVe duongVe) throws IOException {
        DauDay a = THEO_MA.get(ma);
        if (a == null) return;                             // ma sai hoac cuoc goi da ket thuc
        a.duongVe = duongVe;
        if (a.benKia.duongVe != null) a.benKia.duongVe.gui(tieng);
    }
}
