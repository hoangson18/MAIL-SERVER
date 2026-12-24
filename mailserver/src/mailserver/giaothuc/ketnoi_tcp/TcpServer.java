// SERVER TCP DA LUONG, dung chung cho SMTP, POP3, chat
// mo cong (bind), lap accept(), moi client giao cho 1 thread trong pool (toi da 200)
package mailserver.giaothuc.ketnoi_tcp;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import mailserver.Config;

/**
 * Server TCP da luong dung chung cho SMTP / POP3 / CHAT / cong Internet: 1 thread accept + 1 pool phuc vu (moi client 1 thread).
 * Du 200 client thi client tiep theo nhan cau bao ban roi bi dong ket noi, server khong bi nghen.
 */
public class TcpServer implements Runnable {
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
