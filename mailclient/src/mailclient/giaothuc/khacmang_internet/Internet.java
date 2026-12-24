// KET NOI KHI HAI MAY KHAC MANG: TLS toi cong 443 cua duong ham Tailscale
package mailclient.giaothuc.khacmang_internet;

import java.io.IOException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.net.ssl.*;

import mailclient.Config;

/**
 * [FR25] Noi toi server o mang khac. Nguoi dung nhap ten mien (vd qsmail.abc.ts.net) thi di duong nay, nhap IP thi noi thang.
 * Tu Internet chi vao duoc cong 443 cua server va bat buoc ma hoa TLS (xem CongInternet ben server), nen:
 *   1. mo TLS toi cong 443. Chung chi do Let's Encrypt cap nen Java tu kiem tra duoc, khong can nho dau van tay nhu TlsClient
 *   2. gui dong dau = ten dich vu: SMTP | POP3 | CHAT | VOICE ma. Tu do noi chuyen y nhu trong mang LAN
 */
public final class Internet {
    private Internet() {}

    /** Ten mien = co chu cai o sau dau cham. IP chi co so; ten may trong mang LAN thi khong co dau cham. */
    public static boolean la(String mayChu) { return mayChu.matches("(?i).+\\..*[a-z].*"); }

    /**
     * 1 ten mien co nhieu dia chi IP, moi IP la 1 cua vao cua Funnel va chi giu duoc 20 ket noi cung luc.
     * Vi vay chon cua ngau nhien cho deu (IPv4 truoc); cua day hoac hong thi thu cua khac, qua 10 giay thi thoi.
     * Server chua chay thi moi cua deu im lang, nen cung bao loi sau 10 giay.
     */
    public static Socket noi(String mayChu, String dichVu) throws IOException {
        System.out.println("C: [qua Internet, " + mayChu + "] " + dichVu.split(" ")[0]);
        IOException loi = null;
        long hanChot = System.currentTimeMillis() + 2 * Config.CHO_KET_NOI_MS;
        try {
            List<InetAddress> cacCua = Arrays.asList(InetAddress.getAllByName(mayChu));
            Collections.shuffle(cacCua);
            cacCua.sort(Comparator.comparing(ip -> ip instanceof Inet6Address));
            for (InetAddress cua : cacCua) {
                if (System.currentTimeMillis() > hanChot) break;
                try { return vaoCua(cua, mayChu, dichVu); } catch (IOException e) { loi = e; }
            }
        } catch (UnknownHostException e) { loi = e; }
        throw new IOException("Không kết nối được tới " + mayChu + " (máy này có Internet chưa, máy chủ đã bật chưa?)", loi);
    }

    private static Socket vaoCua(InetAddress cua, String mayChu, String dichVu) throws IOException {
        Socket s = new Socket();
        try {
            s.connect(new InetSocketAddress(cua, Config.CONG_INTERNET), Config.CHO_KET_NOI_MS);
            s.setSoTimeout(Config.CHO_KET_NOI_MS);
            s.setTcpNoDelay(true);                                 // gui ngay, khong gom goi nho: can cho tieng noi
            SSLSocket tls = (SSLSocket) ((SSLSocketFactory) SSLSocketFactory.getDefault()).createSocket(s, mayChu, s.getPort(), true);
            SSLParameters kiemTra = tls.getSSLParameters();
            kiemTra.setEndpointIdentificationAlgorithm("HTTPS");   // chung chi phai cap cho dung ten mien nay
            tls.setSSLParameters(kiemTra);
            tls.startHandshake();
            tls.getOutputStream().write((dichVu + "\n").getBytes(StandardCharsets.US_ASCII));
            tls.setSoTimeout(Config.CHO_TRA_LOI_MS);
            return tls;
        } catch (IOException e) {
            s.close();
            throw e;
        }
    }
}
