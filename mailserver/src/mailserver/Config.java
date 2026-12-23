package mailserver;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/**
 * Cau hinh chung cua server. Moi gia tri duoc tim theo thu tu:
 *   1. tham so JVM, vd  java -Dsmtp.port=25 -Ddb.user=sa ...
 *   2. file mailserver/cauhinh.properties (moi may 1 file rieng, khong phai sua code)
 *   3. gia tri mac dinh ghi ben duoi
 */
public final class Config {
    private Config() {}

    private static final Map<String, String> TEP_CAU_HINH = docTep("cauhinh.properties");

    // ---- cong mang ----
    public static final int CONG_SMTP = Integer.parseInt(lay("smtp.port", "2525"));
    public static final int CONG_POP3 = Integer.parseInt(lay("pop3.port", "1100"));
    public static final int CONG_CHAT = Integer.parseInt(lay("chat.port", "5000"));
    public static final int CONG_UDP  = Integer.parseInt(lay("udp.port", "5001"));
    public static final int CONG_INTERNET = Integer.parseInt(lay("internet.port", "5002"));      // xem CongInternet
    public static final String TEN_MIEN_INTERNET = lay("internet.tenmien", "");                  // do mo-internet.bat ghi

    // ---- SQL Server (de trong db.user = dang nhap bang tai khoan Windows) ----
    public static final String DB_DRIVER = "lib/mssql-jdbc-12.8.1.jre11.jar";      // nam trong mailserver/
    public static final String DB_MAY  = lay("db.host", "localhost\\SQLEXPRESS");
    public static final String DB_TEN  = lay("db.name", "MailDB");
    public static final String DB_USER = lay("db.user", "sa");
    public static final String DB_PASS = lay("db.pass", "YourPassword123");

    // ---- gioi han ----
    public static final String TEN_MIEN = "mailclient.local";
    public static final int SO_CLIENT_TOI_DA = 200;
    public static final int VAN_BAN_TOI_DA = 1_000_000;      // byte: phan chu cua 1 thu
    public static final int TEP_TOI_DA     = 10_000_000;     // byte: tong tep dinh kem cua 1 thu
    public static final int DU_LIEU_TOI_DA = 16_000_000;     // byte: ca khoi DATA (tep da ma hoa base64)
    public static final int CHO_TOI_DA_MS  = 5 * 60 * 1000;  // client im lang qua 5 phut thi ngat

    private static String lay(String khoa, String macDinh) {
        return System.getProperty(khoa, TEP_CAU_HINH.getOrDefault(khoa, macDinh));
    }

    /** Doi ten file thanh duong dan: tim o thu muc dang chay, neu khong co thi tim trong mailserver/ (khi chay tu VS Code). */
    public static Path duongDan(String ten) {
        Path trongModule = Path.of("mailserver", ten);
        return !Files.exists(Path.of(ten)) && Files.isDirectory(Path.of("mailserver")) ? trongModule : Path.of(ten);
    }

    /** Doc cac dong "khoa=giatri"; bo qua dong trong va dong bat dau bang #. */
    private static Map<String, String> docTep(String ten) {
        Map<String, String> kq = new HashMap<>();
        Path tep = duongDan(ten);
        if (!Files.exists(tep)) return kq;
        try {
            for (String dong : Files.readAllLines(tep)) {
                int i = dong.indexOf('=');
                if (i > 0 && !dong.startsWith("#")) kq.put(dong.substring(0, i).trim(), dong.substring(i + 1).trim());
            }
        } catch (IOException e) {
            System.err.println("Khong doc duoc " + tep + ": " + e.getMessage());
        }
        return kq;
    }
}
