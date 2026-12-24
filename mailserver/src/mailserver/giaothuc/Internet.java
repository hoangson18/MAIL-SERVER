package mailserver.giaothuc;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

import mailserver.Config;
import mailserver.CoSoDuLieu.*;
import mailserver.giaothuc.Tcp.*;
import mailserver.giaothuc.Smtp.*;
import mailserver.giaothuc.Pop3.*;
import mailserver.giaothuc.Chat.*;
import mailserver.giaothuc.CuocGoi.*;

/**
 * CLIENT O MANG KHAC (server, cong 5002, qua duong ham Tailscale).
 *    Moi dich vu di chung 1 cong: dong dau client gui la ten dich vu, server giao cho dung loai phien
 */
public final class Internet {
    private Internet() {}

    /**
     * [FR25] Cong chung (5002) cho client o mang khac, di qua Internet.
     * Duong ham Tailscale Funnel chi dua duoc 1 cong TCP cua may nay ra ngoai, nen moi dich vu dung chung cong nay:
     * dong dau tien client gui la ten dich vu, sau do noi chuyen y nhu ket noi thang trong mang LAN.
     *   SMTP | POP3 | CHAT      giao socket cho phien tuong ung
     *   VOICE ma                am thanh cuoc goi (duong ham khong cho UDP di qua, xem VoiceSession)
     *   GET / HTTP/1.1          mo dia chi bang trinh duyet: hien 1 dong chu, de thu server da len Internet chua
     */
    public static class CongInternet extends TcpServer {
        public CongInternet(UserStore users) {
            super("INTERNET", Config.CONG_INTERNET, socket -> () -> phucVu(socket, users), "ERR Server qua tai, thu lai sau");
        }

        /** Chi nghe trong may (127.0.0.1): nguoi ngoai bat buoc di qua duong ham, noi co ma hoa TLS. */
        @Override protected InetSocketAddress noiNghe() {
            return new InetSocketAddress(InetAddress.getLoopbackAddress(), Config.CONG_INTERNET);
        }

        private static void phucVu(Socket socket, UserStore users) {
            try (socket) {
                socket.setSoTimeout(10_000);
                socket.setTcpNoDelay(true);                         // gui ngay, khong gom goi nho: can cho tieng noi
                InputStream vao = socket.getInputStream();
                String ip = "khong ro IP";
                String[] p = docDong(vao).split(" ");
                if (p[0].equals("PROXY")) {                         // duong ham bao IP that: PROXY TCP4 <ip client> <ip server> <cong> <cong>
                    ip = p[2];
                    p = docDong(vao).split(" ");
                }
                Runnable phien = switch (p[0]) {
                    case "SMTP"  -> new SmtpSession(socket, users);
                    case "POP3"  -> new Pop3Session(socket, users);
                    case "CHAT"  -> new ChatSession(socket, users);
                    case "VOICE" -> new VoiceSession(socket, Long.parseLong(p[1]));
                    case "GET"   -> () -> traLoiTrinhDuyet(socket);
                    default      -> throw new IOException("khong co dich vu nay");
                };
                if (!p[0].equals("GET")) System.out.println("[INTERNET] " + ip + " -> " + p[0]);
                if (phien instanceof Session s) s.tuInternet(ip);
                phien.run();
            } catch (IOException | RuntimeException e) {
                // Bot quet mang go cua suot ngay: lang le dong lai, khong in ra cho khoi roi man hinh
            }
        }

        /** Doc tung byte toi het dong. Khong dung BufferedReader vi no doc lo ca phan cua SMTP / POP3 / CHAT o phia sau. */
        private static String docDong(InputStream vao) throws IOException {
            StringBuilder dong = new StringBuilder();
            for (int b; (b = vao.read()) != '\n'; dong.append((char) b))
                if (b < 0 || dong.length() > 4000) throw new IOException("dong dau khong hop le");
            return dong.toString().trim();
        }

        private static void traLoiTrinhDuyet(Socket socket) {
            try {
                while (!docDong(socket.getInputStream()).isEmpty()) { /* bo qua cac dong header */ }
                byte[] chu = "QSMAIL server đang chạy. Mở ứng dụng QSMAIL rồi nhập địa chỉ này để đăng nhập.".getBytes(StandardCharsets.UTF_8);
                OutputStream ra = socket.getOutputStream();
                ra.write(("HTTP/1.1 200 OK\r\nContent-Type: text/plain; charset=utf-8\r\nContent-Length: " + chu.length
                        + "\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
                ra.write(chu);
            } catch (IOException e) { /* trinh duyet da dong */ }
        }
    }
}
