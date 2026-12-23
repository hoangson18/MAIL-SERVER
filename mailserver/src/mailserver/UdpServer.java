package mailserver;

import java.io.IOException;
import java.net.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import mailserver.chat.CallHub;

/**
 * Server UDP (cong 5001), 1 thread. Khac TcpServer: khong co ket noi, moi goi tin doc lap va co the mat.
 *   [FR17] Tim server  : client phat broadcast "QSMAIL?" -> server tra loi rieng cho client do "QSMAIL! <ten may>".
 *   [FR18] Goi thoai   : goi tin = 8 byte ma cuoc goi + am thanh -> chuyen tiep cho nguoi o dau day ben kia.
 */
public class UdpServer implements Runnable {
    private static final String CAU_HOI = "QSMAIL?";

    @Override
    public void run() {
        try (DatagramSocket socket = new DatagramSocket(Config.noiNghe(Config.CONG_UDP))) {
            System.out.println("[UDP] Dang lang nghe tai port " + Config.CONG_UDP);
            String loiDap = "QSMAIL! " + InetAddress.getLocalHost().getHostName();
            byte[] dem = new byte[2048];
            while (true) {
                DatagramPacket goi = new DatagramPacket(dem, dem.length);
                try {
                    socket.receive(goi);
                    if (new String(dem, 0, goi.getLength(), StandardCharsets.UTF_8).equals(CAU_HOI)) {
                        byte[] tra = loiDap.getBytes(StandardCharsets.UTF_8);
                        socket.send(new DatagramPacket(tra, tra.length, goi.getSocketAddress()));
                        System.out.println("[UDP] Tra loi tim server cho " + goi.getSocketAddress());
                    } else if (goi.getLength() > 8) {
                        chuyenAmThanh(socket, goi);
                    }
                } catch (IOException e) {           // 1 goi loi khong duoc lam dung server
                    System.err.println("[UDP] " + e.getMessage());
                }
            }
        } catch (IOException e) {
            System.err.println("[UDP] Loi server: " + e.getMessage());
        }
    }

    private void chuyenAmThanh(DatagramSocket socket, DatagramPacket goi) throws IOException {
        long ma = ByteBuffer.wrap(goi.getData()).getLong();
        SocketAddress tuDau = goi.getSocketAddress();
        CallHub.chuyenTieng(ma, Arrays.copyOfRange(goi.getData(), 8, goi.getLength()),
                tieng -> socket.send(new DatagramPacket(tieng, tieng.length, tuDau)));
    }
}
