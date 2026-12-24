// MA HOA TLS (server): lenh STARTTLS cua SMTP, chat va STLS cua POP3
package mailserver.giaothuc.baomat_tls;

import java.io.IOException;
import java.net.Socket;
import java.nio.file.*;
import java.security.KeyStore;
import javax.net.ssl.*;

import mailserver.Config;

/**
 * [FR19] Ma hoa TLS cho SMTP / POP3 / CHAT ngay tren cong cu (lenh STARTTLS, STLS).
 * Chung chi tu ky duoc tao 1 lan bang keytool cua JDK, luu o mailserver/qsmail.p12 (khong dua len git).
 * Tao khong duoc thi server van chay binh thuong, chi la khong co TLS.
 */
public final class Tls {
    private Tls() {}

    private static final String TEN_TEP = "qsmail.p12", MAT_KHAU = "qsmail-noi-bo";
    private static SSLSocketFactory xuong;

    public static void khoiDong() {
        try {
            Path tep = Config.duongDan(TEN_TEP).toAbsolutePath();
            if (!Files.exists(tep)) taoChungChi(tep);
            KeyManagerFactory khoa = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            khoa.init(KeyStore.getInstance(tep.toFile(), MAT_KHAU.toCharArray()), MAT_KHAU.toCharArray());
            SSLContext nguCanh = SSLContext.getInstance("TLS");
            nguCanh.init(khoa.getKeyManagers(), null, null);
            xuong = nguCanh.getSocketFactory();
            System.out.println("[TLS] San sang (lenh STARTTLS / STLS)");
        } catch (Exception e) {
            System.err.println("[TLS] Khong bat duoc, server chay khong ma hoa: " + e.getMessage());
        }
    }

    public static boolean sanSang() { return xuong != null; }

    /** Boc socket thuong thanh socket TLS, server dong vai "server" trong buoc bat tay. */
    public static Socket boc(Socket socket) throws IOException {
        SSLSocket ssl = (SSLSocket) xuong.createSocket(socket, null, socket.getPort(), true);
        ssl.setUseClientMode(false);
        return ssl;
    }

    private static void taoChungChi(Path tep) throws IOException, InterruptedException {
        String keytool = Path.of(System.getProperty("java.home"), "bin", "keytool").toString();
        Process p = new ProcessBuilder(keytool, "-genkeypair", "-alias", "qsmail", "-keyalg", "RSA", "-keysize", "2048",
                "-validity", "3650", "-dname", "CN=QSMAIL", "-storetype", "PKCS12", "-keystore", TEN_TEP, "-storepass", MAT_KHAU)
                .directory(tep.getParent().toFile()).redirectErrorStream(true).start();
        String ketQua = new String(p.getInputStream().readAllBytes()).trim();
        if (p.waitFor() != 0) throw new IOException("keytool: " + ketQua);
    }
}
