package mailclient.giaothuc;

import java.io.IOException;
import java.net.Socket;
import java.nio.file.*;
import java.security.*;
import java.security.cert.*;
import java.util.HexFormat;
import javax.net.ssl.*;

import mailclient.Config;

/**
 * TLS (client) - ma hoa ket noi. Chung chi server tu ky nen client ghi nho dau van tay, giong SSH
 */
public final class Tls {
    private Tls() {}

    /**
     * [FR19] Boc socket thanh TLS. Chung chi cua server la tu ky (khong co CA xac nhan), nen lam giong SSH:
     * lan dau ket noi thi ghi nho dau van tay SHA-256 cua chung chi, cac lan sau phai dung dau van tay do.
     */
    static final class TlsClient implements X509TrustManager {
        private final Path tepVanTay;

        private TlsClient(String mayChu) {
            tepVanTay = Config.THU_MUC.resolve(mayChu.replaceAll("[^A-Za-z0-9.-]", "_") + ".tls");
        }

        static Socket boc(Socket socket, String mayChu) throws IOException {
            try {
                SSLContext nguCanh = SSLContext.getInstance("TLS");
                nguCanh.init(null, new TrustManager[]{new TlsClient(mayChu)}, null);
                SSLSocket ssl = (SSLSocket) nguCanh.getSocketFactory().createSocket(socket, mayChu, socket.getPort(), true);
                ssl.startHandshake();
                return ssl;
            } catch (GeneralSecurityException | SSLException e) {
                throw new IOException("Không bật được TLS: " + e.getMessage().replaceFirst("^\\(\\w+\\) ", ""), e);
            }
        }

        @Override public void checkServerTrusted(X509Certificate[] chungChi, String kieu) throws CertificateException {
            try {
                String vanTay = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(chungChi[0].getEncoded()));
                if (!Files.exists(tepVanTay)) {
                    Files.createDirectories(tepVanTay.getParent());
                    Files.writeString(tepVanTay, vanTay);
                } else if (!Files.readString(tepVanTay).trim().equals(vanTay)) {
                    throw new CertificateException("Chứng chỉ của máy chủ đã thay đổi, có thể bị giả mạo. "
                            + "Nếu máy chủ mới cài lại, hãy xóa tệp .mailclient/" + tepVanTay.getFileName());
                }
            } catch (IOException | NoSuchAlgorithmException e) {
                throw new CertificateException(e);
            }
        }

        @Override public void checkClientTrusted(X509Certificate[] chungChi, String kieu) { }
        @Override public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
    }
}
