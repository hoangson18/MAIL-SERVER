package mailclient.giaothuc;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

import mailclient.Config;
import mailclient.giaothuc.Tls.*;

/**
 * TCP (client) - 1 ket noi socket toi server, dung chung cho SMTP, POP3, CHAT.
 *    gui() gui 1 dong lenh, doc() doc 1 dong tra loi
 */
public final class Tcp {
    private Tcp() {}

    /** Boc 1 socket TCP: gui / nhan tung dong UTF-8. SmtpClient, Pop3Client, ChatClient deu dung lop nay. */
    public static class Conn implements Closeable {
        private final String mayChu;
        private Socket socket;
        private BufferedReader vao;
        private Writer ra;

        /** Nhap IP: noi thang toi `cong`. Nhap ten mien: di qua Internet, server chon dich vu theo ten `dichVu`. */
        public Conn(String mayChu, String dichVu, int cong) throws IOException {
            this.mayChu = mayChu;
            socket = Internet.la(mayChu) ? Internet.noi(mayChu, dichVu) : noiThang(mayChu, cong);
            choToiDa(Config.CHO_TRA_LOI_MS);
            moLuong();
        }

        private static Socket noiThang(String mayChu, int cong) throws IOException {
            Socket s = new Socket();
            try {
                s.connect(new InetSocketAddress(mayChu, cong), Config.CHO_KET_NOI_MS);
                return s;
            } catch (IOException e) {
                s.close();
                throw new IOException("Không kết nối được tới " + mayChu + ":" + cong + " (server đã chạy chưa, đúng IP chưa?)", e);
            }
        }

        private void moLuong() throws IOException {
            vao = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            ra = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
        }

        /** Cho server tra loi toi da bao lau (0 = cho mai). */
        public void choToiDa(int ms) throws IOException { socket.setSoTimeout(ms); }

        /** [FR19] Chuyen ket noi dang mo sang TLS bang lenh STARTTLS / STLS. */
        public void batTls(String lenh, String maDongY) throws IOException {
            hoi(lenh, maDongY);
            socket = TlsClient.boc(socket, mayChu);
            moLuong();
        }

        // ============================== gui ==============================

        public synchronized void gui(String dong) throws IOException {
            String in = dong.length() > 200 ? dong.substring(0, 200) + "..." : dong;
            System.out.println("C: " + in.replaceFirst("^(PASS|REG|CHPASS|LOGIN|AUTH PLAIN) .*", "$1 ****"));      // che mat khau
            ra.write(dong + "\r\n");
            ra.flush();
        }

        /** Gui nhieu dong roi dong "."; dong nao bat dau bang "." thi them 1 dau "." (dot-stuffing). */
        public void guiNhieuDong(List<String> dong) throws IOException {
            for (String d : dong) ra.write((d.startsWith(".") ? "." : "") + d + "\r\n");
            System.out.println("C: [" + dong.size() + " dòng nội dung]");
            gui(".");
        }

        // ============================== nhan ==============================

        public String doc() throws IOException {
            String dong = vao.readLine();
            if (dong == null) throw new EOFException("Máy chủ chưa chạy hoặc vừa đóng kết nối");
            return dong;
        }

        /** Doc 1 dong tra loi; khong bat dau bang `ma` thi nem loi kem ly do cua server. */
        public String cho(String ma) throws IOException {
            String dong = doc();
            System.out.println("S: " + dong);
            if (!dong.startsWith(ma)) throw new IOException(dong.replaceFirst("^(-ERR|ERR|\\d{3})[ -]*", ""));
            return dong;
        }

        public String hoi(String lenh, String ma) throws IOException {
            gui(lenh);
            return cho(ma);
        }

        /** Gui lenh POP3 tra ve nhieu dong, doc toi dong "." va bo dot-stuffing. */
        public List<String> hoiNhieuDong(String lenh) throws IOException {
            gui(lenh);
            return docNhieuDong();
        }

        private List<String> docNhieuDong() throws IOException {
            cho("+OK");
            List<String> kq = new ArrayList<>();
            for (String d; !(d = doc()).equals("."); ) kq.add(d.startsWith("..") ? d.substring(1) : d);
            System.out.println("S: [" + kq.size() + " dòng]");
            return kq;
        }

        /** Gui lien 50 lenh roi moi doc 50 ket qua (pipelining): server o xa thi nhanh hon nhieu so voi gui 1 lenh, cho 1 ket qua. */
        public List<List<String>> hoiLienTiep(List<String> lenh) throws IOException {
            List<List<String>> kq = new ArrayList<>();
            for (int i = 0; i < lenh.size(); i += 50) {
                List<String> dot = lenh.subList(i, Math.min(i + 50, lenh.size()));
                for (String l : dot) gui(l);
                for (int j = 0; j < dot.size(); j++) kq.add(docNhieuDong());
            }
            return kq;
        }

        @Override public void close() {
            try { socket.close(); } catch (IOException e) { /* da dong */ }
        }
    }
}
