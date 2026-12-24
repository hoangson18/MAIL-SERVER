package mailserver.giaothuc;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import mailserver.Config;
import mailserver.CoSoDuLieu.*;

/**
 * TCP DA LUONG (server) - khung chung cua SMTP, POP3, CHAT.
 *    TcpServer   mo cong (bind), lap accept(), moi client giao cho 1 thread trong pool (toi da 200)
 *    Session     1 client: doc 1 dong -> tach lenh -> xuLy() -> gui tra loi
 */
public final class Tcp {
    private Tcp() {}

    /**
     * Server TCP da luong dung chung cho SMTP / POP3 / CHAT / cong Internet: 1 thread accept + 1 pool phuc vu (moi client 1 thread).
     * Du 200 client thi client tiep theo nhan cau bao ban roi bi dong ket noi, server khong bi nghen.
     */
    public static class TcpServer implements Runnable {
        private final String ten;
        private final int port;
        private final Function<Socket, Runnable> taoPhien;
        private final String cauBaoBan;
        private final ExecutorService pool;

        public TcpServer(String ten, int port, Function<Socket, Runnable> taoPhien, String cauBaoBan) {
            this.ten = ten;
            this.port = port;
            this.taoPhien = taoPhien;
            this.cauBaoBan = cauBaoBan;
            AtomicInteger soThuTu = new AtomicInteger();
            // SynchronousQueue: khong xep hang, co client la giao ngay cho 1 thread (het thread -> RejectedExecutionException)
            pool = new ThreadPoolExecutor(0, Config.SO_CLIENT_TOI_DA, 60, TimeUnit.SECONDS, new SynchronousQueue<>(),
                    viec -> {
                        Thread t = new Thread(viec, ten + "-worker-" + soThuTu.incrementAndGet());
                        t.setDaemon(true);
                        return t;
                    });
        }

        @Override
        public void run() {
            try (ServerSocket server = new ServerSocket()) {
                server.setReuseAddress(true);
                server.bind(noiNghe());
                System.out.println("[" + ten + "] Dang lang nghe tai port " + port);
                while (true) {
                    Socket client = server.accept();
                    client.setKeepAlive(true);
                    try {
                        pool.execute(taoPhien.apply(client));
                    } catch (RejectedExecutionException quaTai) {
                        reject(client);
                    }
                }
            } catch (IOException e) {
                System.err.println("[" + ten + "] Loi server: " + e.getMessage());
            }
        }

        protected InetSocketAddress noiNghe() { return Config.noiNghe(port); }

        private void reject(Socket client) {
            System.err.println("[" + ten + "] Qua tai, tu choi " + client.getRemoteSocketAddress());
            try (client) {
                client.getOutputStream().write((cauBaoBan + "\r\n").getBytes(StandardCharsets.UTF_8));
            } catch (IOException e) { /* client da bo di */ }
        }
    }

    /**
     * 1 phien lam viec voi 1 client = 1 Runnable chay tren 1 thread cua TcpServer.
     * Vong lap chung cho ca SMTP, POP3, CHAT:  doc 1 dong -> tach "LENH tham so" -> xuLy() -> gui tra loi.
     * Lop con chi can viet xuLy().
     */
    public abstract static class Session implements Runnable {
        private static final java.util.Set<String> LENH_CO_MAT_KHAU = java.util.Set.of("AUTH", "PASS", "REG", "CHPASS", "LOGIN");

        private final String dichVu;                 // "SMTP" | "POP3" | "CHAT"
        private final String loiMayChu;              // cau tra loi khi CSDL gap loi
        protected String diaChi;                     // dia chi IP:cong cua client
        protected boolean quaInternet;               // client o mang khac, vao qua CongInternet
        protected final UserStore users;
        protected Socket socket;
        protected BufferedReader vao;
        private PrintWriter ra;
        protected boolean dangChay = true;           // lenh QUIT dat ve false

        protected Session(String dichVu, Socket socket, UserStore users, String loiMayChu) {
            this.dichVu = dichVu;
            this.socket = socket;
            this.users = users;
            this.loiMayChu = loiMayChu;
            this.diaChi = String.valueOf(socket.getRemoteSocketAddress());
        }

        /** CongInternet goi truoc khi chay phien: socket chi thay 127.0.0.1 cua duong ham, `ip` moi la dia chi that. */
        void tuInternet(String ip) {
            diaChi = ip;
            quaInternet = true;
        }

        /** Xu ly 1 lenh; tra ve dong tra loi, hoac null neu da tu gui roi. */
        protected abstract String xuLy(String lenh, String thamSo) throws IOException;

        /** Loi chao gui ngay khi client ket noi (null = khong chao). */
        protected String loiChao() { return null; }

        /** Don dep khi phien ket thuc, ke ca khi client rot mang. */
        protected void ketThuc() {}

        @Override
        public void run() {
            try {
                socket.setSoTimeout(Config.CHO_TOI_DA_MS);
                moLuong();
                if (loiChao() != null) gui(loiChao());
                String dong;
                while (dangChay && (dong = vao.readLine()) != null) {
                    String[] p = dong.strip().split("\\s+", 2);
                    String lenh = p[0].toUpperCase(Locale.ROOT), thamSo = p.length > 1 ? p[1] : "";
                    ghiNhatKy(lenh, dong);
                    String traLoi;
                    if (lenh.equals("STARTTLS") || lenh.equals("STLS")) { batTls(lenh); continue; }
                    try {
                        traLoi = xuLy(lenh, thamSo);
                    } catch (DbException e) {
                        System.err.println("[" + dichVu + "] Loi CSDL: " + e.getMessage());
                        traLoi = loiMayChu;
                    }
                    if (traLoi != null) gui(traLoi);
                }
            } catch (IOException e) {
                System.err.println("[" + dichVu + "] Mat ket noi " + diaChi + ": " + e.getMessage());
            } finally {
                ketThuc();
                dongSocket();
                System.out.println("[" + dichVu + "] Dong ket noi " + diaChi);
            }
        }

        private void moLuong() throws IOException {
            vao = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            ra = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
        }

        /** [FR19] Nang cap ket noi dang mo thanh TLS (STARTTLS cua SMTP/CHAT, STLS cua POP3). */
        private void batTls(String lenh) throws IOException {
            String loi = lenh.equals("STLS") ? "-ERR" : dichVu.equals("SMTP") ? "454" : "ERR";
            if (!Tls.sanSang()) { gui(loi + " Server chua bat TLS"); return; }
            gui((lenh.equals("STLS") ? "+OK" : dichVu.equals("SMTP") ? "220" : "OK") + " Bat dau TLS");
            socket = Tls.boc(socket);
            moLuong();                                // tu day moi du lieu deu duoc ma hoa
        }

        /** Gui 1 dong. synchronized vi thread cua client khac cung co the gui vao phien nay (chat, bao thu moi). */
        protected synchronized void gui(String dong) {
            if (ra == null) return;
            ra.print(dong + "\r\n");
            ra.flush();
        }

        /** Gui nhieu dong, ket thuc bang dong "."; dong nao bat dau bang "." thi them 1 dau "." (dot-stuffing). */
        protected synchronized void guiNhieuDong(String noiDung) {
            for (String dong : noiDung.split("\n", -1)) ra.print((dong.startsWith(".") ? "." : "") + dong + "\r\n");
            gui(".");
        }

        protected void dongSocket() {
            try { socket.close(); } catch (IOException e) { /* da dong */ }
        }

        /** In lenh ra console, che mat khau. Chat khong in noi dung tin nhan. */
        private void ghiNhatKy(String lenh, String dong) {
            if (dichVu.equals("CHAT")) return;
            System.out.println("[" + dichVu + " <- " + diaChi + "] " + (LENH_CO_MAT_KHAU.contains(lenh) ? lenh + " ****" : dong));
        }
    }
}
