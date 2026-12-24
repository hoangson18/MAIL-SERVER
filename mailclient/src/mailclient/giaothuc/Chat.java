package mailclient.giaothuc;

import java.io.*;
import java.util.concurrent.*;

import mailclient.Config;
import mailclient.DuLieu.*;
import mailclient.giaothuc.Tcp.*;

/**
 * NHAN TIN (client, noi toi TCP cong 5000, giu ket noi lau dai).
 *    1 luong gui, 1 luong doc; 30 giay gui PING 1 lan de biet con mang khong
 */
public final class Chat {
    private Chat() {}

    /**
     * [FR10][FR11] Ket noi chat (cong 5000), giu mo suot phien lam viec.
     *   1 luong doc : cho dong moi tu server roi bao cho Listener.
     *   1 luong gui : gui lan luot tung dong, nho vay giao dien khong bi treo khi mang cham.
     */
    public static class ChatClient implements Closeable {
        /** Chu y: duoc goi tren luong doc, muon doi giao dien phai qua SwingUtilities.invokeLater. */
        public interface Listener {
            /** 1 dong tu server, vd nhan("MSG", "quoc son 1766480000000 xin chao"). */
            void nhan(String lenh, String thamSo);
            /** Mat ket noi. biDa = true: tai khoan vua dang nhap o may khac (KICK). */
            void dong(String lyDo, boolean biDa);
        }

        private final Conn ketNoi;
        private final ScheduledExecutorService luongGui = Executors.newSingleThreadScheduledExecutor(viec -> nen(viec, "chat-gui"));
        private volatile boolean daDong;                     // chinh nguoi dung dong

        /** Ket noi va dang nhap; nem IOException neu that bai. */
        public ChatClient(Account tk, Listener nghe) throws IOException {
            ketNoi = new Conn(tk.mayChu(), "CHAT", Config.CONG_CHAT);
            try {
                if (tk.tls()) ketNoi.batTls("STARTTLS", "OK");
                ketNoi.hoi("LOGIN " + tk.ten() + " " + tk.matKhau(), "OK");
            } catch (IOException e) {
                close();
                throw e;
            }
            ketNoi.choToiDa(90_000);                         // 90 giay khong nghe gi (ke ca PONG) la da mat mang
            luongGui.scheduleAtFixedRate(() -> gui("PING"), 30, 30, TimeUnit.SECONDS);
            nen(() -> docMai(nghe), "chat-doc").start();
        }

        private static Thread nen(Runnable viec, String ten) {
            Thread t = new Thread(viec, ten);
            t.setDaemon(true);
            return t;
        }

        public void gui(String dong) {
            if (daDong) return;
            luongGui.execute(() -> {
                try { ketNoi.gui(dong); } catch (IOException e) { ketNoi.close(); }      // luong doc se bao mat ket noi
            });
        }

        private void docMai(Listener nghe) {
            String lyDo = "Mất kết nối tới server chat";
            boolean biDa = false;
            try {
                while (true) {
                    String[] p = ketNoi.doc().split(" ", 2);
                    String thamSo = p.length > 1 ? p[1] : "";
                    if (p[0].equals("KICK")) { lyDo = "Tài khoản vừa đăng nhập ở nơi khác"; biDa = true; }
                    else nghe.nhan(p[0], thamSo);
                }
            } catch (IOException e) {
                if (!daDong) nghe.dong(lyDo, biDa);
            } finally {
                close();
            }
        }

        @Override public void close() {
            daDong = true;
            luongGui.shutdownNow();
            ketNoi.close();
        }
    }
}
