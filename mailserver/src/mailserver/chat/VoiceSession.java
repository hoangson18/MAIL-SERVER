package mailserver.chat;

import java.io.*;
import java.net.Socket;
import java.util.concurrent.*;

/**
 * [FR18][FR25] Am thanh cuoc goi cua client o mang khac: cung goi 320 byte nhu UDP nhung gui noi tiep nhau tren TCP.
 * 1 luong doc tieng cua client nay, 1 luong gui tieng cua ben kia ve.
 */
public class VoiceSession implements Runnable {
    private static final int CO_GOI = 320;                 // 20 ms tieng, trung voi VoiceClient

    private final Socket socket;
    private final long ma;
    private final BlockingQueue<byte[]> choGui = new ArrayBlockingQueue<>(10);       // 10 goi = 0,2 giay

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
            InputStream vao = socket.getInputStream();
            byte[] goi;
            while ((goi = vao.readNBytes(CO_GOI)).length == CO_GOI) CallHub.chuyenTieng(ma, goi, this::xepHang);
        } catch (IOException e) { /* client cup may */ }
        luongGui.interrupt();
    }

    /** Hang doi day (mang cua client nay cham) thi bo goi cu nhat: tha mat tieng con hon tre dan. */
    private void xepHang(byte[] tieng) {
        if (tieng.length == CO_GOI) while (!choGui.offer(tieng)) choGui.poll();
    }

    private void guiMai() {
        try {
            while (true) socket.getOutputStream().write(choGui.take());
        } catch (IOException | InterruptedException e) { /* cuoc goi ket thuc */ }
    }
}
