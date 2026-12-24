package mailclient.giaothuc;

import java.io.IOException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

import mailclient.Config;

/**
 * UDP BROADCAST (client) - tim may chu trong mang LAN.
 *    Phat "QSMAIL?" toi ca mang, server nao nghe thay thi tra loi "QSMAIL! <ten may>"
 */
public final class Udp {
    private Udp() {}

    /** [FR17] Tim server trong mang LAN bang UDP broadcast: hoi "QSMAIL?", server nao co mat thi dap "QSMAIL! <ten may>". */
    public static final class ServerFinder {
        private ServerFinder() {}

        /** Tra ve ten may -> IP cua cac server tra loi trong 1,5 giay. */
        public static Map<String, String> tim() throws IOException {
            Map<String, String> kq = new LinkedHashMap<>();
            byte[] cauHoi = "QSMAIL?".getBytes(StandardCharsets.UTF_8), dem = new byte[256];
            try (DatagramSocket socket = new DatagramSocket()) {
                socket.setBroadcast(true);
                for (InetAddress dich : diaChiPhat()) {
                    try { socket.send(new DatagramPacket(cauHoi, cauHoi.length, dich, Config.CONG_UDP)); }
                    catch (IOException e) { /* card mang nay khong gui duoc, thu card khac */ }
                }
                long hetGio = System.currentTimeMillis() + 1500;
                for (long con; (con = hetGio - System.currentTimeMillis()) > 0; ) {
                    socket.setSoTimeout((int) con);
                    DatagramPacket goi = new DatagramPacket(dem, dem.length);
                    socket.receive(goi);
                    String dap = new String(dem, 0, goi.getLength(), StandardCharsets.UTF_8);
                    if (dap.startsWith("QSMAIL! ")) kq.putIfAbsent(dap.substring(8), goi.getAddress().getHostAddress());
                }
            } catch (SocketTimeoutException e) { /* het gio cho: tra ve nhung gi da tim duoc */ }
            return kq;
        }

        /** May nay + dia chi broadcast cua tung card mang (vd 192.168.1.255). */
        private static List<InetAddress> diaChiPhat() throws IOException {
            List<InetAddress> kq = new ArrayList<>(List.of(InetAddress.getByName("127.0.0.1")));
            for (NetworkInterface card : Collections.list(NetworkInterface.getNetworkInterfaces()))
                if (card.isUp()) for (InterfaceAddress d : card.getInterfaceAddresses())
                    if (d.getBroadcast() != null) kq.add(d.getBroadcast());
            return kq;
        }
    }
}
