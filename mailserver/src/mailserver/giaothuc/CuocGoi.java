package mailserver.giaothuc;

import java.io.*;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

import mailserver.CoSoDuLieu.GroupStore.*;
import mailserver.giaothuc.Chat.*;

/**
 * GOI THOAI, GOI VIDEO NHOM (server).
 *    Bao hieu (do chuong, nghe, cup may) di qua TCP cua Chat; tieng va hinh di qua UDP (xem Udp.java)
 *    CallHub        ai dang trong cuoc goi, chuyen tieng / hinh cho nhung nguoi con lai
 *    VoiceSession   tieng / hinh cua client o mang khac, di bang TCP
 */
public final class CuocGoi {
    private CuocGoi() {}

    /**
     * [FR18] Cac cuoc goi thoai / video dang dien ra, moi nhom toi da 1 cuoc.
     *   Bao hieu (moi goi, nhan, ket thuc) di qua kenh chat TCP vi khong duoc phep mat.
     *   Tieng va hinh di qua UDP (UdpServer) vi can nhanh, mat vai goi khong sao; client o mang khac thi qua TCP (VoiceSession).
     * A: CALL id VIDEO -> cac thanh vien nhan "CALL id A VIDEO" -> B: ACCEPT id -> B nhan "CALLOK id ma"
     *    -> moi nguoi trong cuoc goi nhan "CALLWHO id A,B" -> gui tieng, hinh kem ma cua minh.
     */
    public static final class CallHub {
        private CallHub() {}

        /** Cach dua tieng, hinh ve cho 1 nguoi: goi UDP hoac ket noi TCP. */
        public interface DuongVe { void gui(byte[] goi) throws IOException; }

        /** choNghe: dang do chuong; dangNoi: da vao cuoc goi. */
        private record Cuoc(long nhom, List<String> thanhVien, Set<String> choNghe, List<Nguoi> dangNoi) {}

        /** 1 nguoi trong cuoc goi. `ma` ngau nhien 64 bit: tieng, hinh phai mang dung ma nay moi duoc chuyen tiep. */
        private static final class Nguoi {
            final String ten;
            final Cuoc cuoc;
            final long ma = NGAU_NHIEN.nextLong();
            volatile DuongVe duongVe;                          // biet duoc sau goi tieng dau tien
            Nguoi(String ten, Cuoc cuoc) { this.ten = ten; this.cuoc = cuoc; }
        }

        private static final SecureRandom NGAU_NHIEN = new SecureRandom();
        private static final Map<Long, Cuoc> THEO_NHOM = new HashMap<>();
        private static final Map<Long, Nguoi> THEO_MA = new ConcurrentHashMap<>();

        /** Nhom dang co cuoc goi thi vao luon, chua co thi do chuong cac thanh vien dang online va ranh. */
        static synchronized String goi(String tu, long nhom, String kieu, List<String> thanhVien) {
            if (THEO_NHOM.containsKey(nhom)) return vao(tu, nhom);
            Set<String> ranh = thanhVien.stream().filter(t -> !t.equals(tu) && ChatHub.isOnline(t) && !dangBan(t))
                    .collect(Collectors.toSet());
            if (ranh.isEmpty()) return "CALLEND " + nhom + " khong co ai ranh";
            THEO_NHOM.put(nhom, new Cuoc(nhom, thanhVien, ranh, new CopyOnWriteArrayList<>()));
            for (String t : ranh) ChatHub.sendTo(t, "CALL " + nhom + " " + tu + " " + kieu);
            return vao(tu, nhom);
        }

        static synchronized String vao(String ten, long nhom) {
            Cuoc c = THEO_NHOM.get(nhom);
            if (c == null) return "CALLEND " + nhom;
            if (dangBan(ten)) return "ERR Ban dang trong 1 cuoc goi";
            Nguoi n = new Nguoi(ten, c);
            c.choNghe.remove(ten);
            c.dangNoi.add(n);
            THEO_MA.put(n.ma, n);
            ChatHub.sendTo(ten, "CALLOK " + nhom + " " + n.ma);
            baoAiDangNoi(c);
            return null;
        }

        /** Tu choi, cup may hoac rot mang deu di qua day. Chi con 1 nguoi va khong cho ai nua thi ket thuc ca cuoc goi. */
        static synchronized void roi(String ten, long nhom) {
            Cuoc c = THEO_NHOM.get(nhom);
            if (c == null || !(c.choNghe.remove(ten) | c.dangNoi.removeIf(n -> n.ten.equals(ten)))) return;
            THEO_MA.values().removeIf(n -> n.ten.equals(ten));
            if (c.dangNoi.size() > 1 || c.dangNoi.size() == 1 && !c.choNghe.isEmpty()) { baoAiDangNoi(c); return; }
            THEO_NHOM.remove(nhom);
            Set<String> canBao = new HashSet<>(c.thanhVien);
            for (Nguoi n : c.dangNoi) { THEO_MA.remove(n.ma); canBao.add(n.ten); }
            canBao.remove(ten);
            for (String t : canBao) ChatHub.sendTo(t, "CALLEND " + nhom);
        }

        static synchronized void roiHet(String ten) { for (long nhom : List.copyOf(THEO_NHOM.keySet())) roi(ten, nhom); }

        private static boolean dangBan(String ten) { return THEO_MA.values().stream().anyMatch(n -> n.ten.equals(ten)); }

        private static void baoAiDangNoi(Cuoc c) {
            String ds = c.dangNoi.stream().map(n -> n.ten).collect(Collectors.joining(","));
            for (Nguoi n : c.dangNoi) ChatHub.sendTo(n.ten, "CALLWHO " + c.nhom + " " + ds);
        }

        /**
         * 1 goi tieng / hinh cua nguoi mang `ma`: chuyen cho moi nguoi khac trong cuoc goi, dong thoi nho `duongVe` cua nguoi nay.
         * Goi vao = loai + du lieu; goi ra = loai + do dai ten + ten nguoi noi + du lieu, de ben nhan biet cua ai.
         */
        public static void chuyen(long ma, byte[] goi, DuongVe duongVe) throws IOException {
            Nguoi a = THEO_MA.get(ma);
            if (a == null || goi.length == 0) return;          // ma sai hoac cuoc goi da ket thuc
            a.duongVe = duongVe;
            byte[] ten = a.ten.getBytes(StandardCharsets.UTF_8);
            byte[] ra = ByteBuffer.allocate(goi.length + 1 + ten.length)
                    .put(goi[0]).put((byte) ten.length).put(ten).put(goi, 1, goi.length - 1).array();
            for (Nguoi n : a.cuoc.dangNoi) if (n != a && n.duongVe != null) n.duongVe.gui(ra);
        }
    }

    /**
     * [FR18][FR25] Tieng va hinh cuoc goi cua client o mang khac: cung goi nhu UDP nhung gui noi tiep nhau tren TCP,
     * truoc moi goi co 2 byte do dai. 1 luong doc goi cua client nay, 1 luong gui goi cua nhung nguoi khac ve.
     */
    public static class VoiceSession implements Runnable {
        private static final int GOI_TOI_DA = 2048, HINH = 2;  // trung voi VoiceClient

        private final Socket socket;
        private final long ma;
        private final BlockingQueue<byte[]> choGui = new ArrayBlockingQueue<>(60);

        public VoiceSession(Socket socket, long ma) {
            this.socket = socket;
            this.ma = ma;
        }

        @Override
        public void run() {
            Thread luongGui = new Thread(this::guiMai, "VOICE-gui");
            luongGui.setDaemon(true);
            luongGui.start();
            try {
                DataInputStream vao = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
                while (true) {
                    int dai = vao.readUnsignedShort();
                    if (dai > GOI_TOI_DA) break;
                    CallHub.chuyen(ma, vao.readNBytes(dai), this::xepHang);
                }
            } catch (IOException e) { /* client cup may */ }
            luongGui.interrupt();
        }

        /** Mang cua client nay cham: hang doi day nua thi bo hinh, day han thi bo goi cu nhat. Tha mat tieng con hon tre dan. */
        private void xepHang(byte[] goi) {
            if (goi[0] == HINH && choGui.size() > 30) return;
            while (!choGui.offer(goi)) choGui.poll();
        }

        private void guiMai() {
            try {
                while (true) {
                    byte[] goi = choGui.take();
                    socket.getOutputStream().write(ByteBuffer.allocate(2 + goi.length).putShort((short) goi.length).put(goi).array());
                }
            } catch (IOException | InterruptedException e) { /* cuoc goi ket thuc */ }
        }
    }
}
