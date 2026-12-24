// GOI TU MANG KHAC (server): tieng / hinh di bang TCP vi duong ham khong cho UDP
package mailserver.giaothuc.goi_udp;

import java.io.*;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.util.concurrent.*;

/**
 * [FR18][FR25] Tieng va hinh cuoc goi cua client o mang khac: cung goi nhu UDP nhung gui noi tiep nhau tren TCP,
 * truoc moi goi co 2 byte do dai. 1 luong doc goi cua client nay, 1 luong gui goi cua nhung nguoi khac ve.
 */
public class VoiceSession implements Runnable {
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
