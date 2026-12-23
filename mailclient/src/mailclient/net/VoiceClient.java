package mailclient.net;

import java.io.*;
import java.net.*;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.function.Consumer;
import javax.sound.sampled.*;

import mailclient.Config;

/**
 * [FR18] Truyen am thanh cuoc goi: moi 20 ms gui 1 goi 320 byte (8000 mau/giay, 16 bit, 1 kenh = 128 kbit/s).
 *   Trong mang LAN: UDP, vi can nhanh. Mat vai goi chi nghe re, con cho gui lai (nhu TCP) thi tieng bi tre.
 *   Qua Internet  : TCP, vi duong ham khong cho UDP di qua. Ben nao cham thi bo bot goi cu (xem VoiceSession, nhanMai).
 */
public class VoiceClient implements Closeable {
    private static final AudioFormat DINH_DANG = new AudioFormat(8000, 16, 1, true, false);
    private static final int CO_GOI = 320;

    /** Duong truyen am thanh 2 chieu toi server. */
    private interface Duong extends Closeable {
        void gui(byte[] tieng) throws IOException;
        byte[] nhan() throws IOException;
    }

    private final Consumer<String> khiLoi;
    private volatile Duong duong;                                      // null = dang mo
    private volatile boolean tatMic, daDong;

    /** khiLoi duoc goi khi khong mo duoc micro / loa, hoac dut duong truyen giua chung. */
    public VoiceClient(String mayChu, long ma, Consumer<String> khiLoi) {
        this.khiLoi = khiLoi;
        new Thread(() -> chay(mayChu, ma), "goi-nhan").start();
    }

    public void tatMic(boolean tat) { tatMic = tat; }

    /** Mo duong truyen roi chay 2 luong: luong nay nhan tieng phat ra loa, luong "goi-gui" thu tieng gui di. */
    private void chay(String mayChu, long ma) {
        try (Duong d = Internet.la(mayChu) ? new DuongTcp(Internet.noi(mayChu, "VOICE " + ma))
                                           : new DuongUdp(new DatagramSocket(), InetAddress.getByName(mayChu), ma)) {
            duong = d;
            if (daDong) return;                                        // vua cup may trong luc dang mo
            new Thread(() -> guiMai(d), "goi-gui").start();
            nhanMai(d);
        } catch (IOException e) {
            if (!daDong) khiLoi.accept("Mất đường truyền âm thanh của cuộc gọi");
        }
    }

    /** Micro -> server. Tat mic thi van gui goi im lang. */
    private void guiMai(Duong d) {
        byte[] tieng = new byte[CO_GOI];
        try (TargetDataLine mic = AudioSystem.getTargetDataLine(DINH_DANG)) {
            mic.open(DINH_DANG, CO_GOI * 10);
            mic.start();
            while (!daDong) {
                mic.read(tieng, 0, CO_GOI);                            // cho du 20 ms tieng
                if (tatMic) Arrays.fill(tieng, (byte) 0);
                d.gui(tieng);
            }
        } catch (LineUnavailableException | IllegalArgumentException e) {
            khiLoi.accept("Không mở được micro");
        } catch (IOException e) { /* da ket thuc cuoc goi */ }
    }

    /** Server -> loa. Loa con day thi bo goi nay, de tieng khong bi don lai va tre dan. */
    private void nhanMai(Duong d) throws IOException {
        try (SourceDataLine loa = AudioSystem.getSourceDataLine(DINH_DANG)) {
            loa.open(DINH_DANG, CO_GOI * 10);
            loa.start();
            while (true) {
                byte[] tieng = d.nhan();
                if (loa.available() >= tieng.length) loa.write(tieng, 0, tieng.length & ~1);      // 1 mau = 2 byte
            }
        } catch (LineUnavailableException | IllegalArgumentException e) {
            khiLoi.accept("Không mở được loa");
        }
    }

    /** Dong duong truyen thi ca 2 luong tu thoat va tra lai micro, loa. */
    @Override public void close() {
        daDong = true;
        try { if (duong != null) duong.close(); } catch (IOException e) { /* da dong */ }
    }

    // ============================== 2 loai duong truyen ==============================

    /** Moi goi UDP kem 8 byte ma cuoc goi, vi cac goi doc lap voi nhau. */
    private record DuongUdp(DatagramSocket socket, InetAddress mayChu, long ma) implements Duong {
        @Override public void gui(byte[] tieng) throws IOException {
            byte[] goi = ByteBuffer.allocate(8 + tieng.length).putLong(ma).put(tieng).array();
            socket.send(new DatagramPacket(goi, goi.length, mayChu, Config.CONG_UDP));
        }
        @Override public byte[] nhan() throws IOException {
            DatagramPacket goi = new DatagramPacket(new byte[2048], 2048);
            socket.receive(goi);
            return Arrays.copyOf(goi.getData(), goi.getLength());
        }
        @Override public void close() { socket.close(); }
    }

    /** Ma cuoc goi da gui 1 lan luc ket noi; sau do cac goi 320 byte noi tiep nhau. */
    private record DuongTcp(Socket socket) implements Duong {
        @Override public void gui(byte[] tieng) throws IOException { socket.getOutputStream().write(tieng); }
        @Override public byte[] nhan() throws IOException {
            byte[] tieng = socket.getInputStream().readNBytes(CO_GOI);
            if (tieng.length < CO_GOI) throw new EOFException("server dong duong tieng");
            return tieng;
        }
        @Override public void close() throws IOException { socket.close(); }
    }
}
