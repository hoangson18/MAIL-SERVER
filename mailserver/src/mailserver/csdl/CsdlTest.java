// CSDL cua che do tu test (H2, khong can SQL Server)
package mailserver.csdl;

import java.nio.file.*;
import java.util.*;

import mailserver.Config;

/**
 * CSDL cua che do tu test tren 1 may (tham so -Dtest, muc "4. Tu test tren 1 may" trong VS Code).
 * Dung H2: ca he quan tri CSDL la 1 file .jar chay ngay trong server, nen may khong can cai SQL Server.
 * Du lieu nam rieng trong mailserver/dulieu-test, xoa thu muc nay la lam lai tu dau.
 */
public final class CsdlTest {
    private CsdlTest() {}

    static final String DRIVER = "lib/h2-2.4.240.jar";                   // nam trong mailserver/
    static final Path THU_MUC = Config.duongDan("dulieu-test").toAbsolutePath();
    /** MODE=MSSQLServer: H2 hieu cach viet cua SQL Server (TOP, ISNULL, IDENTITY, NVARCHAR(MAX)...). */
    static final String DIA_CHI = "jdbc:h2:file:" + THU_MUC.resolve("MailDB")
            + ";MODE=MSSQLServer;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000";

    /** Vai cho H2 viet khac, vd "IF OBJECT_ID('users') IS NULL CREATE TABLE users" -> "CREATE TABLE IF NOT EXISTS users". */
    static String dich(String sql) {
        return sql.replaceFirst("^IF .*? (CREATE TABLE|CREATE INDEX|ALTER TABLE \\w+ ADD) ", "$1 IF NOT EXISTS ")
                .replace("FORMAT(GETDATE()", "FORMATDATETIME(GETDATE()");
    }

    /** Moi lan bat server test: an, binh, cuong luon dang nhap duoc bang mat khau 1234. */
    public static void taoTaiKhoan(UserStore users) {
        for (String ten : List.of("an", "binh", "cuong"))
            if (users.register(ten, "1234") != null) users.datLaiMatKhau(ten, "1234");
    }
}
