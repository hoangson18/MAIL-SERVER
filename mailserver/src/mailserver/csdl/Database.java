// CSDL: ket noi SQL Server, tao bang, chay cau SQL
package mailserver.csdl;

import java.io.IOException;
import java.net.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.function.Supplier;

import mailserver.Config;

/**
 * Tang truy cap SQL Server qua JDBC. Moi cau SQL trong chuong trinh deu di qua 5 ham:
 *   truyVan  : SELECT nhieu dong          motDong : SELECT 1 dong (null neu khong co)
 *   capNhat  : INSERT / UPDATE / DELETE   them    : INSERT va lay id vua sinh
 *   giaoDich : gom nhieu cau thanh 1 giao dich (loi thi rollback het)
 * Tham so luon truyen qua dau ? cua PreparedStatement -> chan SQL injection.
 * Ket noi dung xong duoc cat lai cho cau SQL sau (connection pool), xem voiKetNoi.
 * Che do test (Config.TEST) cung chay cac cau SQL nay, nhung tren CSDL rieng khong can SQL Server, xem CsdlTest.
 */
public final class Database {
    private Database() {}

    /** Cach doi 1 dong ket qua thanh doi tuong Java. */
    public interface DocDong<T> { T doc(ResultSet rs) throws SQLException; }
    private interface ChayLenh<T> { T chay(PreparedStatement ps) throws SQLException; }
    private interface DungKetNoi<T> { T chay(Connection kn) throws SQLException; }

    /** Ket noi cua giao dich dang mo tren thread hien tai (null = khong o trong giao dich). */
    private static final ThreadLocal<Connection> GIAO_DICH = new ThreadLocal<>();
    /** Ket noi dang ranh, giu toi da 20 cai de dung lai: moi lan dang nhap SQL Server ton khoang 0,3 giay. */
    private static final Queue<Connection> RANH = new ArrayBlockingQueue<>(20);
    private static final String MAY_CHU = timCong(Config.DB_MAY);
    private static Driver driver;

    // ============================== 5 ham dung chung ==============================

    public static <T> List<T> truyVan(String sql, DocDong<T> cach, Object... thamSo) {
        return chay(sql, false, thamSo, ps -> {
            List<T> kq = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) kq.add(cach.doc(rs)); }
            return kq;
        });
    }

    public static <T> T motDong(String sql, DocDong<T> cach, Object... thamSo) {
        List<T> kq = truyVan(sql, cach, thamSo);
        return kq.isEmpty() ? null : kq.get(0);
    }

    /** Tra ve so dong bi tac dong. */
    public static int capNhat(String sql, Object... thamSo) {
        return chay(sql, false, thamSo, PreparedStatement::executeUpdate);
    }

    /** INSERT, tra ve id tu tang vua sinh. */
    public static long them(String sql, Object... thamSo) {
        return chay(sql, true, thamSo, ps -> {
            ps.executeUpdate();
            try (ResultSet khoa = ps.getGeneratedKeys()) { khoa.next(); return khoa.getLong(1); }
        });
    }

    /** Moi cau SQL chay ben trong `viec` dung chung 1 ket noi: xong thi commit, co loi thi rollback toan bo. */
    public static <T> T giaoDich(Supplier<T> viec) {
        if (GIAO_DICH.get() != null) return viec.get();          // da o trong giao dich ngoai
        return voiKetNoi(kn -> {
            kn.setAutoCommit(false);
            GIAO_DICH.set(kn);
            try {
                T kq = viec.get();
                kn.commit();
                kn.setAutoCommit(true);                          // tra ve nhu cu cho cau SQL sau dung lai
                return kq;
            } catch (RuntimeException e) {
                kn.rollback();
                throw e;
            } finally {
                GIAO_DICH.remove();
            }
        });
    }

    private static <T> T chay(String sql, boolean layId, Object[] thamSo, ChayLenh<T> viec) {
        return voiKetNoi(kn -> {
            try (PreparedStatement ps = kn.prepareStatement(Config.TEST ? CsdlTest.dich(sql) : sql,
                    layId ? Statement.RETURN_GENERATED_KEYS : Statement.NO_GENERATED_KEYS)) {
                for (int i = 0; i < thamSo.length; i++) ps.setObject(i + 1, thamSo[i]);
                return viec.chay(ps);
            }
        });
    }

    // ============================== ket noi ==============================

    /** Chay `viec` tren 1 ket noi roi cat ket noi do vao RANH cho lan sau. Gap loi thi dong han, khong dung lai. */
    private static <T> T voiKetNoi(DungKetNoi<T> viec) {
        Connection chung = GIAO_DICH.get(), kn = null;
        try {
            if (chung != null) return viec.chay(chung);          // dang trong giao dich: dung ket noi cua no
            kn = layKetNoi();
            T kq = viec.chay(kn);
            if (RANH.offer(kn)) kn = null;                       // da cat lai thi khong dong
            return kq;
        } catch (SQLException e) {
            throw new DbException(e.getMessage(), e);
        } finally {
            if (kn != null) dong(kn);
        }
    }

    /** Lay 1 ket noi dang ranh con dung duoc, khong co thi mo moi. */
    private static Connection layKetNoi() throws SQLException {
        for (Connection kn; (kn = RANH.poll()) != null; dong(kn))
            if (kn.isValid(2)) return kn;                        // khong con dung duoc khi SQL Server khoi dong lai
        return ketNoi(Config.DB_TEN);
    }

    private static void dong(Connection kn) {
        try { kn.close(); } catch (SQLException e) { /* da hong san */ }
    }

    private static Connection ketNoi(String csdl) throws SQLException {
        Properties dangNhap = new Properties();
        if (Config.TEST) return driver.connect(CsdlTest.DIA_CHI, dangNhap);
        if (Config.DB_USER.isEmpty()) {
            dangNhap.put("integratedSecurity", "true");
        } else {
            dangNhap.put("user", Config.DB_USER);
            dangNhap.put("password", Config.DB_PASS);
        }
        return driver.connect("jdbc:sqlserver://" + MAY_CHU + ";databaseName=" + csdl
                + ";encrypt=false;trustServerCertificate=true;loginTimeout=10", dangNhap);
    }

    /**
     * Tu nap driver JDBC trong mailserver/lib, khong phu thuoc classpath: tren Windows, Java khong doc duoc
     * file .jar khai trong classpath neu duong dan co dau tieng Viet.
     */
    @SuppressWarnings("resource")                                         // giu mo suot thoi gian server chay
    private static Driver napDriver() {
        var jar = Config.duongDan(Config.TEST ? CsdlTest.DRIVER : Config.DB_DRIVER).toAbsolutePath();
        String lop = Config.TEST ? "org.h2.Driver" : "com.microsoft.sqlserver.jdbc.SQLServerDriver";
        try {
            return (Driver) new URLClassLoader(new URL[] {jar.toUri().toURL()})
                    .loadClass(lop).getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException | IOException e) {
            throw new DbException("Khong thay driver JDBC: " + jar, e);
        }
    }

    /**
     * "localhost\SQLEXPRESS" -> "localhost:53090". Binh thuong driver hoi cong qua dich vu SQL Browser (UDP 1434),
     * nhung may cai SQL Express hay tat dich vu nay, nen doc thang so cong trong Registry cua Windows.
     */
    private static String timCong(String may) {
        String[] p = may.split("\\\\", 2);
        if (p.length < 2 || !p[0].equalsIgnoreCase("localhost")) return may;
        String goc = "HKLM\\SOFTWARE\\Microsoft\\Microsoft SQL Server\\";
        String maBan = docRegistry(goc + "Instance Names\\SQL", p[1]);                        // vd MSSQL16.SQLEXPRESS
        String khoa = goc + maBan + "\\MSSQLServer\\SuperSocketNetLib\\Tcp\\IPAll";
        String cong = docRegistry(khoa, "TcpPort");
        if (cong.isEmpty()) cong = docRegistry(khoa, "TcpDynamicPorts");
        return cong.matches("\\d+") ? "localhost:" + cong : may;
    }

    private static String docRegistry(String khoa, String ten) {
        try {
            Process p = new ProcessBuilder("reg", "query", khoa, "/v", ten).redirectErrorStream(true).start();
            for (String dong : new String(p.getInputStream().readAllBytes()).split("\\R"))
                if (dong.contains("REG_SZ")) return dong.substring(dong.indexOf("REG_SZ") + 6).trim();
        } catch (IOException e) { /* khong phai Windows: giu nguyen dia chi */ }
        return "";
    }

    // ============================== tao CSDL ==============================

    /** Tao CSDL, bang, chi muc neu chua co. Chay lai nhieu lan van an toan; CSDL cu duoc bo sung cot moi. */
    public static void init() {
        driver = napDriver();
        if (!Config.TEST) taoCsdl();                                      // H2 tu tao file khi ket noi lan dau

        taoBang("users", """
                id            INT IDENTITY(1,1) PRIMARY KEY,
                username      NVARCHAR(100) NOT NULL UNIQUE,
                password_hash NVARCHAR(255) NOT NULL,
                salt          NVARCHAR(255) NOT NULL,
                created_at    NVARCHAR(50)  NOT NULL DEFAULT (FORMAT(GETDATE(),'yyyy-MM-dd HH:mm:ss'))""");
        taoBang("mailboxes", """
                id      INT IDENTITY(1,1) PRIMARY KEY,
                user_id INT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                name    NVARCHAR(100) NOT NULL DEFAULT 'INBOX',
                CONSTRAINT uq_mailbox UNIQUE (user_id, name)""");
        taoBang("mails", """
                id         INT IDENTITY(1,1) PRIMARY KEY,
                mailbox_id INT NOT NULL REFERENCES mailboxes(id) ON DELETE CASCADE,
                sender     NVARCHAR(255) NOT NULL,
                recipient  NVARCHAR(MAX) NOT NULL,
                subject    NVARCHAR(500) NOT NULL DEFAULT '',
                body       NVARCHAR(MAX) NOT NULL DEFAULT '',
                sent_at    NVARCHAR(50)  NOT NULL DEFAULT (FORMAT(GETDATE(),'yyyy-MM-dd HH:mm:ss'))""");
        capNhat("ALTER TABLE mails ALTER COLUMN recipient NVARCHAR(MAX) NOT NULL");                 // CSDL cu chi cho 255 ky tu
        themCot("mails", "cc", "NVARCHAR(MAX) NULL");
        themCot("mails", "bcc", "NVARCHAR(MAX) NULL");
        themCot("mails", "starred", "BIT NOT NULL DEFAULT 0");
        themCot("mails", "snooze_until", "BIGINT NULL");
        themCot("mails", "orig_mailbox", "NVARCHAR(20) NULL");
        themCot("mails", "send_at", "BIGINT NULL");                       // [FR20] gio gui cua thu hen gio
        taoBang("attachments", """
                id           INT IDENTITY(1,1) PRIMARY KEY,
                mail_id      INT NOT NULL REFERENCES mails(id) ON DELETE CASCADE,
                file_name    NVARCHAR(255) NOT NULL,
                content_type NVARCHAR(100) NOT NULL DEFAULT 'application/octet-stream',
                byte_size    INT NOT NULL,
                file_data    VARBINARY(MAX) NOT NULL""");
        taoBang("chat_messages", """
                id          INT IDENTITY(1,1) PRIMARY KEY,
                sender_id   INT NOT NULL REFERENCES users(id),
                receiver_id INT NULL REFERENCES users(id),
                content     NVARCHAR(MAX) NOT NULL,
                sent_at     BIGINT NOT NULL,
                delivered   INT NOT NULL DEFAULT 0""");
        taoBang("chat_groups", """
                id         INT IDENTITY(1,1) PRIMARY KEY,
                name       NVARCHAR(100) NOT NULL,
                created_at BIGINT NOT NULL""");
        taoBang("group_members", """
                group_id    INT NOT NULL REFERENCES chat_groups(id) ON DELETE CASCADE,
                user_id     INT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                joined_at   BIGINT NOT NULL,
                last_msg_id BIGINT NOT NULL DEFAULT 0,
                CONSTRAINT pk_group_members PRIMARY KEY (group_id, user_id)""");
        taoBang("group_messages", """
                id        BIGINT IDENTITY(1,1) PRIMARY KEY,
                group_id  INT NOT NULL REFERENCES chat_groups(id) ON DELETE CASCADE,
                sender_id INT NOT NULL REFERENCES users(id),
                kind      NVARCHAR(10) NOT NULL,
                content   NVARCHAR(MAX) NOT NULL DEFAULT '',
                sent_at   BIGINT NOT NULL""");

        taoChiMuc("idx_mails_mailbox", "mails(mailbox_id)");
        taoChiMuc("idx_attachments_mail", "attachments(mail_id)");
        taoChiMuc("idx_chat_pair", "chat_messages(sender_id, receiver_id)");
        taoChiMuc("idx_chat_pending", "chat_messages(receiver_id, delivered)");
        taoChiMuc("idx_group_messages_group", "group_messages(group_id, id)");
        taoChiMuc("idx_group_members_user", "group_members(user_id)");
        System.out.println("[DB] San sang: " + (Config.TEST ? CsdlTest.THU_MUC : Config.DB_MAY + " / " + Config.DB_TEN));
    }

    private static void taoCsdl() {
        try (Connection kn = ketNoi("master"); Statement st = kn.createStatement()) {
            String ten = Config.DB_TEN.replace("]", "").replace("'", "");
            st.execute("IF DB_ID('" + ten + "') IS NULL CREATE DATABASE [" + ten + "]");
        } catch (SQLException e) {
            throw new DbException(e.getMessage() + "\n  -> May chu: " + MAY_CHU + ", tai khoan: "
                    + (Config.DB_USER.isEmpty() ? "(Windows)" : Config.DB_USER)
                    + "\n  -> Xem muc 'Cai dat SQL Server' trong README.md"
                    + "\n  -> May khong co SQL Server ma chi muon test: trong VS Code chon '4. Tu test tren 1 may'", e);
        }
    }

    private static void taoBang(String ten, String cacCot) {
        capNhat("IF OBJECT_ID('" + ten + "') IS NULL CREATE TABLE " + ten + " (" + cacCot + ")");
    }
    private static void themCot(String bang, String cot, String kieu) {
        capNhat("IF COL_LENGTH('" + bang + "','" + cot + "') IS NULL ALTER TABLE " + bang + " ADD " + cot + " " + kieu);
    }
    private static void taoChiMuc(String ten, String tren) {
        capNhat("IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name='" + ten + "') CREATE INDEX " + ten + " ON " + tren);
    }
}
