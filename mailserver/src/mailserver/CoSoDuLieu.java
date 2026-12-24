package mailserver;

import java.io.IOException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.function.Supplier;
import java.util.regex.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import mailserver.CoSoDuLieu.MailStore.Mail;
import mailserver.CoSoDuLieu.MailStore.Tep;

/**
 * MOI CAU SQL CUA SERVER. Phan mang goi vao day, khong viet SQL o noi khac.
 *
 *   PHAN 1  KET NOI, TAO BANG   Database, CsdlTest (CSDL cua che do tu test), DbException
 *   PHAN 2  TAI KHOAN           UserStore (bam mat khau PBKDF2)
 *   PHAN 3  THU                 MailStore, Mime (tach thu thanh chu + tep)
 *   PHAN 4  TIN NHAN, NHOM      ChatStore, GroupStore
 */
public final class CoSoDuLieu {
    private CoSoDuLieu() {}

    // ====================================================================================================
    // PHAN 1: KET NOI, TAO BANG
    // ====================================================================================================

    /**
     * Tang truy cap SQL Server qua JDBC. Moi cau SQL trong chuong trinh deu di qua 5 ham:
     *   truyVan  : SELECT nhieu dong          motDong : SELECT 1 dong (null neu khong co)
     *   capNhat  : INSERT / UPDATE / DELETE   them    : INSERT va lay id vua sinh
     *   giaoDich : gom nhieu cau thanh 1 giao dich (loi thi rollback het)
     * Tham so luon truyen qua dau ? cua PreparedStatement -> chan SQL injection.
     * Ket noi dung xong duoc cat lai cho cau SQL sau (connection pool), xem voiKetNoi.
     * Che do test (Config.TEST) cung chay cac cau SQL nay, nhung tren CSDL rieng khong can SQL Server, xem CsdlTest.
     */
    public static final class Database {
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

    /**
     * CSDL cua che do tu test tren 1 may (tham so -Dtest, muc "4. Tu test tren 1 may" trong VS Code).
     * Dung H2: ca he quan tri CSDL la 1 file .jar chay ngay trong server, nen may khong can cai SQL Server.
     * Du lieu nam rieng trong mailserver/dulieu-test, xoa thu muc nay la lam lai tu dau.
     */
    static final class CsdlTest {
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
        static void taoTaiKhoan(UserStore users) {
            for (String ten : List.of("an", "binh", "cuong"))
                if (users.register(ten, "1234") != null) users.datLaiMatKhau(ten, "1234");
        }
    }

    /** Loi CSDL. La loi unchecked nen noi goi khong phai try/catch SQLException khap noi. */
    public static class DbException extends RuntimeException {
        private static final long serialVersionUID = 1L;
        public DbException(String loi, Throwable goc) { super(loi, goc); }
    }

    // ====================================================================================================
    // PHAN 2: TAI KHOAN
    // ====================================================================================================

    /** Tai khoan nguoi dung (bang users). Mat khau luu dang bam PBKDF2 + salt, khong bao gio luu nguyen van. */
    public static class UserStore {
        /** Cac thu muc cua moi tai khoan. SCHEDULED chua thu hen gio gui. */
        public static final String[] HOP_THU = {"INBOX", "SENT", "DRAFTS", "TRASH", "SCHEDULED"};
        public static final String MAT_KHAU_CAP_LAI = "Admin123";

        private static final Pattern TEN_HOP_LE = Pattern.compile("[a-z0-9._-]{2,32}");
        private static final SecureRandom NGAU_NHIEN = new SecureRandom();

        /** "Son@mailclient.local" -> "son" */
        public static String chuanHoa(String ten) {
            return ten == null ? "" : ten.trim().toLowerCase(Locale.ROOT).replaceFirst("@.*", "");
        }

        /** id trong bang users, -1 neu khong co tai khoan nay. */
        public static long idOf(String ten) {
            Long id = Database.motDong("SELECT id FROM users WHERE username = ?", rs -> rs.getLong(1), chuanHoa(ten));
            return id == null ? -1 : id;
        }

        public boolean exists(String ten) { return idOf(ten) > 0; }

        public List<String> allUsernames() {
            return Database.truyVan("SELECT username FROM users ORDER BY username", rs -> rs.getString(1));
        }

        /** [FR02] Dang nhap: bam mat khau vua go voi salt da luu roi so sanh. */
        public boolean authenticate(String ten, String matKhau) {
            String[] dong = Database.motDong("SELECT password_hash, salt FROM users WHERE username = ?",
                    rs -> new String[]{rs.getString(1), rs.getString(2)}, chuanHoa(ten));
            if (dong == null || matKhau == null) return false;
            String bamThu = bam(matKhau, Base64.getDecoder().decode(dong[1]));
            return MessageDigest.isEqual(bamThu.getBytes(), dong[0].getBytes());      // so sanh thoi gian co dinh
        }

        /** [FR01] Dang ky. Tra ve null neu thanh cong, nguoc lai la cau bao loi. */
        public synchronized String register(String ten, String matKhau) {
            String u = chuanHoa(ten);
            if (!TEN_HOP_LE.matcher(u).matches()) return "Username 2-32 ky tu, chi gom a-z, 0-9, dau . _ -";
            if (matKhauSai(matKhau)) return "Mat khau it nhat 4 ky tu va khong co khoang trang";
            if (exists(u)) return "Tai khoan da ton tai";

            byte[] salt = taoSalt();
            Database.giaoDich(() -> {
                long id = Database.them("INSERT INTO users(username, password_hash, salt) VALUES (?,?,?)",
                        u, bam(matKhau, salt), Base64.getEncoder().encodeToString(salt));
                for (String hop : HOP_THU) Database.capNhat("INSERT INTO mailboxes(user_id, name) VALUES (?,?)", id, hop);
                return id;
            });
            System.out.println("[UserStore] Dang ky moi: " + u);
            return null;
        }

        /** [FR14] Dat mat khau moi (khong hoi mat khau cu). Tra ve null neu thanh cong. */
        public synchronized String datLaiMatKhau(String ten, String matKhauMoi) {
            if (matKhauSai(matKhauMoi)) return "Mat khau it nhat 4 ky tu va khong co khoang trang";
            byte[] salt = taoSalt();
            int soDong = Database.capNhat("UPDATE users SET password_hash = ?, salt = ? WHERE username = ?",
                    bam(matKhauMoi, salt), Base64.getEncoder().encodeToString(salt), chuanHoa(ten));
            if (soDong == 0) return "Tai khoan khong ton tai";
            System.out.println("[UserStore] Da dat lai mat khau cho: " + chuanHoa(ten));
            return null;
        }

        /** [FR15] Doi mat khau: phai dung mat khau cu. */
        public String doiMatKhau(String ten, String matKhauCu, String matKhauMoi) {
            return authenticate(ten, matKhauCu) ? datLaiMatKhau(ten, matKhauMoi) : "Mat khau cu khong chinh xac";
        }

        private static boolean matKhauSai(String mk) {
            return mk == null || mk.length() < 4 || mk.chars().anyMatch(Character::isWhitespace);
        }

        private static byte[] taoSalt() {
            byte[] salt = new byte[16];
            NGAU_NHIEN.nextBytes(salt);
            return salt;
        }

        private static String bam(String matKhau, byte[] salt) {
            try {
                byte[] kq = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                        .generateSecret(new PBEKeySpec(matKhau.toCharArray(), salt, 10_000, 256)).getEncoded();
                return Base64.getEncoder().encodeToString(kq);
            } catch (GeneralSecurityException e) {
                throw new IllegalStateException(e);
            }
        }

        // ============================== luc khoi dong server ==============================

        /** Bang users dang rong thi nap tai khoan mau tu file users.txt (moi dong "ten:matkhau"). */
        public void importLegacyIfEmpty(String tenTep) {
            Path tep = Config.duongDan(tenTep);
            if (!Files.exists(tep) || !allUsernames().isEmpty()) return;
            try {
                int soLuong = 0;
                for (String dong : Files.readAllLines(tep)) {
                    String[] p = dong.trim().split(":", 2);
                    if (p.length < 2 || dong.startsWith("#")) continue;
                    String loi = register(p[0], p[1].trim());
                    if (loi == null) soLuong++;
                    else System.out.println("[UserStore] Bo qua '" + p[0] + "': " + loi);
                }
                System.out.println("[UserStore] Da nhap " + soLuong + " tai khoan tu " + tep);
            } catch (IOException e) {
                System.err.println("[UserStore] Khong doc duoc " + tep + ": " + e.getMessage());
            }
        }

        /** Tai khoan cu con thieu thu muc nao thi tao them. */
        public void ensureDefaultMailboxes() {
            for (String hop : HOP_THU)
                Database.capNhat("INSERT INTO mailboxes(user_id, name) SELECT u.id, ? FROM users u WHERE NOT EXISTS "
                        + "(SELECT 1 FROM mailboxes mb WHERE mb.user_id = u.id AND mb.name = ?)", hop, hop);
        }
    }

    // ====================================================================================================
    // PHAN 3: THU
    // ====================================================================================================

    /**
     * Doc / ghi thu trong bang mails va attachments. Moi thu nam trong 1 hop thu (mailboxes) cua 1 nguoi dung,
     * nen gui 1 thu cho 3 nguoi = 3 ban trong INBOX + 1 ban trong SENT cua nguoi gui.
     */
    public static final class MailStore {
        private MailStore() {}

        /** Tep dinh kem. Khi liet ke thu thi duLieu = null (chi can ten va kich thuoc). */
        public record Tep(long id, String ten, String loai, long kichThuoc, byte[] duLieu) {}

        /** 1 buc thu: dung cho ca thu doc tu CSDL lan thu client vua gui len. */
        public static final class Mail {
            public long id;
            public String nguoiGui = "", nguoiNhan = "", cc = "", bcc = "", tieuDe = "", noiDung = "", ngayGui = "";
            public String hopThu = "INBOX";
            public String hopThuCu;              // thu muc truoc khi vao thung rac (de khoi phuc)
            public boolean coSao;
            public long anDen;                   // [FR16] tam an toi luc nao (epoch ms), 0 = khong an
            public long guiLuc;                  // [FR20] hen gio gui (epoch ms), 0 = gui ngay
            public final List<Tep> tep = new ArrayList<>();

            /** Dang van ban tra cho client qua lenh RETR: header + dong trong + noi dung. */
            public String render() {
                StringBuilder sb = new StringBuilder();
                sb.append("From: ").append(motDong(nguoiGui)).append("\nTo: ").append(motDong(nguoiNhan)).append('\n');
                if (!cc.isEmpty()) sb.append("Cc: ").append(motDong(cc)).append('\n');
                if (!bcc.isEmpty()) sb.append("Bcc: ").append(motDong(bcc)).append('\n');
                sb.append("Date: ").append(ngayGui).append("\nSubject: ").append(motDong(tieuDe)).append('\n');
                sb.append("X-Mailbox: ").append(hopThu).append('\n');
                if (hopThuCu != null) sb.append("X-Orig-Mailbox: ").append(hopThuCu).append('\n');
                if (coSao) sb.append("X-Starred: 1\n");
                if (anDen > 0) sb.append("X-Snooze-Until: ").append(anDen).append('\n');
                if (guiLuc > 0) sb.append("X-Send-At: ").append(guiLuc).append('\n');
                for (Tep t : tep) sb.append("X-Attachment: ").append(t.id).append(';').append(t.kichThuoc).append(';')
                                    .append(URLEncoder.encode(t.ten, StandardCharsets.UTF_8)).append('\n');
                return sb.append('\n').append(noiDung).toString();
            }

            public int size() { return render().getBytes(StandardCharsets.UTF_8).length; }

            private static String motDong(String s) { return s.replace('\r', ' ').replace('\n', ' '); }
        }

        /** Doan SQL dung chung: chi dong toi thu cua dung nguoi dung nay (dau ? = ten dang nhap). */
        private static final String CUA_USER = " FROM mails m JOIN mailboxes mb ON mb.id = m.mailbox_id "
                + "JOIN users u ON u.id = mb.user_id AND u.username = ? ";
        /** Nhu tren nhung cho UPDATE, DELETE: thu so ? phai nam trong 1 thu muc cua nguoi dung ?. */
        private static final String THU_CUA = " WHERE id = ? AND mailbox_id IN "
                + "(SELECT mb.id FROM mailboxes mb JOIN users u ON u.id = mb.user_id WHERE u.username = ?)";

        /** id thu muc (INBOX, SENT, TRASH...) cua 1 nguoi. */
        private static long idHop(String user, String hop) {
            Long id = Database.motDong("SELECT mb.id FROM mailboxes mb JOIN users u ON u.id = mb.user_id "
                    + "WHERE u.username = ? AND mb.name = ?", rs -> rs.getLong(1), user, hop);
            if (id == null) throw new DbException("Khong co hop thu " + hop + " cua " + user, null);
            return id;
        }

        // ============================== gui / luu ==============================

        /** [FR03] Gui thu trong 1 giao dich: moi nguoi nhan 1 ban INBOX + 1 ban "Da gui". Loi giua chung thi khong ai nhan. */
        public static void guiThu(String nguoiGui, Mail m, Collection<String> nguoiNhan) {
            Database.giaoDich(() -> {
                for (String ten : nguoiNhan) deliver(ten, m);
                return deliverSentCopy(nguoiGui, m);
            });
        }

        /** Bo 1 ban vao INBOX cua nguoi nhan (khong kem Bcc de giu kin nguoi nhan an danh). */
        public static long deliver(String nguoiNhan, Mail m) { return luu(nguoiNhan, "INBOX", m, false); }

        /** Bo 1 ban vao SENT cua nguoi gui (co Bcc). */
        public static long deliverSentCopy(String nguoiGui, Mail m) { return luu(nguoiGui, "SENT", m, true); }

        /** Luu thu nhap; idCu > 0 thi thay cho ban nhap cu. Tra ve id moi. */
        public static long luuNhap(String user, long idCu, Mail m) {
            return Database.giaoDich(() -> {
                Database.capNhat("DELETE FROM mails WHERE id = ? AND mailbox_id = ?", idCu, idHop(user, "DRAFTS"));
                return luu(user, "DRAFTS", m, true);
            });
        }

        /** [FR20] Cat thu hen gio vao hop SCHEDULED, DelayedSender se gui khi den gio. */
        public static void henGio(String nguoiGui, Mail m) {
            Database.giaoDich(() -> luu(nguoiGui, "SCHEDULED", m, true));
        }

        private static long luu(String user, String hopThu, Mail m, boolean giuBcc) {
            long id = Database.them("INSERT INTO mails(mailbox_id, sender, recipient, cc, bcc, subject, body, send_at) "
                            + "VALUES (?,?,?,?,?,?,?,?)", idHop(user, hopThu), m.nguoiGui, m.nguoiNhan, m.cc, giuBcc ? m.bcc : "",
                    m.tieuDe, m.noiDung, hopThu.equals("SCHEDULED") ? m.guiLuc : null);
            for (Tep t : m.tep)
                Database.capNhat("INSERT INTO attachments(mail_id, file_name, content_type, byte_size, file_data) VALUES (?,?,?,?,?)",
                        id, t.ten, t.loai, (int) t.kichThuoc, t.duLieu);
            return id;
        }

        // ============================== doc ==============================

        /** [FR05][FR06] Tat ca thu cua 1 nguoi (moi thu muc), cu truoc moi sau, kem ten cac tep dinh kem. */
        public static List<Mail> list(String user) {
            Map<Long, Mail> theoId = new LinkedHashMap<>();
            for (Mail m : docThu(CUA_USER + "ORDER BY m.id", user)) theoId.put(m.id, m);
            Database.truyVan("SELECT a.mail_id, a.id, a.file_name, a.content_type, a.byte_size" + CUA_USER
                    + "JOIN attachments a ON a.mail_id = m.id ORDER BY a.id", rs -> {
                Mail m = theoId.get(rs.getLong(1));
                return m != null && m.tep.add(new Tep(rs.getLong(2), rs.getString(3), rs.getString(4), rs.getLong(5), null));
            }, user);
            return new ArrayList<>(theoId.values());
        }

        private static List<Mail> docThu(String dieuKien, Object... thamSo) {
            return Database.truyVan("SELECT m.id, m.sender, m.recipient, m.cc, m.bcc, m.subject, m.body, m.sent_at, mb.name, "
                    + "m.orig_mailbox, m.starred, m.snooze_until, m.send_at" + dieuKien, rs -> {
                Mail m = new Mail();
                m.id = rs.getLong(1);
                m.nguoiGui = rs.getString(2);
                m.nguoiNhan = rs.getString(3);
                m.cc = Objects.toString(rs.getString(4), "");
                m.bcc = Objects.toString(rs.getString(5), "");
                m.tieuDe = rs.getString(6);
                m.noiDung = rs.getString(7);
                m.ngayGui = rs.getString(8);
                m.hopThu = rs.getString(9);
                m.hopThuCu = rs.getString(10);
                m.coSao = rs.getBoolean(11);
                m.anDen = rs.getLong(12);            // NULL doc ra la 0
                m.guiLuc = rs.getLong(13);
                return m;
            }, thamSo);
        }

        /** [FR12] Noi dung 1 tep; null neu tep khong thuoc thu cua nguoi nay. */
        public static Tep layTep(String user, long tepId) {
            return Database.motDong("SELECT a.id, a.file_name, a.content_type, a.byte_size, a.file_data" + CUA_USER
                    + "JOIN attachments a ON a.mail_id = m.id WHERE a.id = ?",
                    rs -> new Tep(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getLong(4), rs.getBytes(5)), user, tepId);
        }

        // ============================== sao, tam an, thung rac (tra ve false neu khong tim thay thu) ==============================

        /** [FR16] */
        public static boolean ganSao(String user, long id, boolean coSao) {
            return Database.capNhat("UPDATE mails SET starred = ?" + THU_CUA, coSao, id, user) > 0;
        }

        /** [FR16] luc = 0 la bo tam an. */
        public static boolean tamAn(String user, long id, long luc) {
            return Database.capNhat("UPDATE mails SET snooze_until = ?" + THU_CUA, luc == 0 ? null : luc, id, user) > 0;
        }

        /**
         * [FR16] Chuyen thu sang INBOX / TRASH / DRAFTS. Vao thung rac thi nho thu muc cu de con khoi phuc.
         * DRAFTS chi dung cho thu hen gio: huy hen thi thu tro ve ban nhap.
         */
        public static boolean chuyen(String user, long id, String dich) {
            return Database.giaoDich(() -> {
                String cu = Database.motDong("SELECT mb.name" + CUA_USER + "WHERE m.id = ?", rs -> rs.getString(1), user, id);
                if (cu == null || cu.equals(dich) || dich.equals("DRAFTS") && !cu.equals("SCHEDULED")) return false;
                String nhoLai = !dich.equals("TRASH") ? null : cu.equals("SCHEDULED") ? "DRAFTS" : cu;
                return Database.capNhat("UPDATE mails SET mailbox_id = ?, orig_mailbox = ?, snooze_until = NULL, send_at = NULL "
                        + "WHERE id = ? AND mailbox_id = ?", idHop(user, dich), nhoLai, id, idHop(user, cu)) > 0;
            });
        }

        /** [FR16] Khoi phuc tu thung rac ve thu muc cu (khong ro thi ve INBOX). */
        public static boolean khoiPhuc(String user, long id) {
            return Database.giaoDich(() -> {
                String cu = Database.motDong("SELECT ISNULL(m.orig_mailbox, 'INBOX')" + CUA_USER + "WHERE m.id = ? AND mb.name = 'TRASH'",
                        rs -> rs.getString(1), user, id);
                return cu != null && Database.capNhat("UPDATE mails SET mailbox_id = ?, orig_mailbox = NULL WHERE id = ?",
                        idHop(user, cu), id) > 0;
            });
        }

        /** [FR16] Xoa vinh vien moi thu trong thung rac, tra ve so thu da xoa. */
        public static int donThungRac(String user) {
            return Database.capNhat("DELETE FROM mails WHERE mailbox_id = ?", idHop(user, "TRASH"));
        }

        /** [FR07] Xoa vinh vien 1 thu (tep dinh kem tu xoa theo nho ON DELETE CASCADE). */
        public static void delete(String user, long id) {
            Database.capNhat("DELETE FROM mails" + THU_CUA, id, user);
        }

        // ============================== [FR20] thu hen gio ==============================

        /** Cac thu hen gio da den luc gui, kem noi dung tep. */
        public static List<Mail> thuDenHen() {
            List<Mail> ds = docThu(" FROM mails m JOIN mailboxes mb ON mb.id = m.mailbox_id "
                    + "WHERE mb.name = 'SCHEDULED' AND m.send_at <= ? ORDER BY m.send_at", System.currentTimeMillis());
            for (Mail m : ds)
                m.tep.addAll(Database.truyVan("SELECT id, file_name, content_type, byte_size, file_data FROM attachments WHERE mail_id = ?",
                        rs -> new Tep(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getLong(4), rs.getBytes(5)), m.id));
            return ds;
        }

        /** Giao thu hen gio: ban goc chuyen SCHEDULED -> SENT, moi nguoi nhan 1 ban. false neu nguoi dung vua huy hen. */
        public static boolean giaoThuHen(Mail m, Collection<String> nguoiNhan) {
            return Database.giaoDich(() -> {
                String chu = UserStore.chuanHoa(m.nguoiGui);
                int soDong = Database.capNhat("UPDATE mails SET mailbox_id = ?, send_at = NULL, sent_at = FORMAT(GETDATE(),'yyyy-MM-dd HH:mm:ss') "
                        + "WHERE id = ? AND mailbox_id = ?", idHop(chu, "SENT"), m.id, idHop(chu, "SCHEDULED"));
                if (soDong == 0) return false;
                for (String ten : nguoiNhan) deliver(ten, m);
                return true;
            });
        }
    }

    /**
     * [FR12] Phan tich noi dung nhan duoc sau lenh DATA / SAVE:
     *   thu thuong        : header (Subject, To, Cc, Bcc) + dong trong + noi dung
     *   thu co dinh kem   : multipart/mixed, moi tep la 1 phan ma hoa base64
     * Nem IllegalArgumentException neu base64 sai.
     */
    public static final class Mime {
        private Mime() {}

        private static final Pattern DONG_HEADER = Pattern.compile("[A-Za-z][A-Za-z0-9-]*:.*");

        /** 1 khoi = header + cac dong noi dung (ca buc thu, hoac 1 phan cua thu multipart). */
        private record Khoi(Map<String, String> header, List<String> dong) {
            String lay(String ten) { return header.getOrDefault(ten, ""); }
        }

        public static Mail phanTich(List<String> dong) {
            Khoi thu = tachKhoi(dong);
            Mail m = new Mail();
            m.nguoiNhan = thu.lay("to");
            m.cc = thu.lay("cc");
            m.bcc = thu.lay("bcc");
            m.tieuDe = cat(thu.lay("subject"), 500);

            String kieu = thu.lay("content-type");
            String ranhGioi = kieu.toLowerCase(Locale.ROOT).startsWith("multipart/") ? thamSo(kieu, "boundary") : null;
            if (ranhGioi == null || ranhGioi.isEmpty()) {
                m.noiDung = String.join("\n", thu.dong);
                return m;
            }
            List<String> phanChu = new ArrayList<>();
            for (List<String> phan : tachPhan(thu.dong, ranhGioi)) {
                Khoi k = tachKhoi(phan);
                byte[] duLieu = giaiMa(k);
                String ten = tenTep(k);
                if (ten == null) phanChu.add(new String(duLieu, StandardCharsets.UTF_8));
                else m.tep.add(new Tep(0, ten, cat(k.lay("content-type").split(";")[0].trim(), 100), duLieu.length, duLieu));
            }
            m.noiDung = String.join("\n", phanChu);
            return m;
        }

        /** Tach header va noi dung tai dong trong dau tien. Neu phan tren khong dung dang header thi coi tat ca la noi dung. */
        private static Khoi tachKhoi(List<String> dong) {
            Map<String, String> header = new HashMap<>();
            int trong = dong.indexOf("");
            String khoa = null;
            for (int i = 0; i < trong; i++) {
                String d = dong.get(i);
                if (khoa != null && (d.startsWith(" ") || d.startsWith("\t"))) {           // header bi ngat xuong dong
                    header.merge(khoa, " " + d.trim(), String::concat);
                } else if (DONG_HEADER.matcher(d).matches()) {
                    int haiCham = d.indexOf(':');
                    khoa = d.substring(0, haiCham).toLowerCase(Locale.ROOT);
                    header.put(khoa, d.substring(haiCham + 1).trim());
                } else {
                    return new Khoi(Map.of(), dong);
                }
            }
            return new Khoi(header, trong < 0 ? dong : dong.subList(trong + 1, dong.size()));
        }

        /** Cat noi dung multipart theo cac dong "--ranhGioi", dung lai o "--ranhGioi--". */
        private static List<List<String>> tachPhan(List<String> dong, String ranhGioi) {
            List<List<String>> kq = new ArrayList<>();
            for (String d : dong) {
                String t = d.stripTrailing();
                if (t.equals("--" + ranhGioi + "--")) break;
                if (t.equals("--" + ranhGioi)) kq.add(new ArrayList<>());
                else if (!kq.isEmpty()) kq.get(kq.size() - 1).add(d);
            }
            return kq;
        }

        private static byte[] giaiMa(Khoi k) {
            if (k.lay("content-transfer-encoding").equalsIgnoreCase("base64"))
                return Base64.getDecoder().decode(String.join("", k.dong).replaceAll("\\s", ""));
            return String.join("\n", k.dong).getBytes(StandardCharsets.UTF_8);
        }

        /** Ten tep dinh kem; null neu phan nay la van ban. Uu tien filename*=UTF-8''... (co dau) roi filename="...". */
        private static String tenTep(Khoi k) {
            String viTri = k.lay("content-disposition"), ten = thamSo(viTri, "filename*");
            if (ten != null) ten = URLDecoder.decode(ten.replaceFirst("^.*''", "").replace("+", "%2B"), StandardCharsets.UTF_8);
            if (ten == null) ten = thamSo(viTri, "filename");
            if (ten == null) ten = thamSo(k.lay("content-type"), "name");
            if (ten == null && !viTri.toLowerCase(Locale.ROOT).startsWith("attachment")) return null;
            ten = ten == null ? "" : ten.replaceAll("^.*[/\\\\]", "").replaceAll("\\p{Cntrl}", "").trim();   // bo duong dan
            return ten.isEmpty() ? "attachment" : cat(ten, 200);
        }

        /** thamSo("multipart/mixed; boundary=\"x\"", "boundary") -> x ; null neu khong co. */
        private static String thamSo(String header, String ten) {
            Matcher m = Pattern.compile("(?i)(?:^|;)\\s*" + Pattern.quote(ten) + "\\s*=\\s*(?:\"([^\"]*)\"|([^;]*))").matcher(header);
            if (!m.find()) return null;
            return m.group(1) != null ? m.group(1) : m.group(2).trim();
        }

        private static String cat(String s, int toiDa) { return s.length() > toiDa ? s.substring(0, toiDa) : s; }

        /** "a@x, B <b@x>; c" -> tap ten dang nhap [a, b, c]. */
        public static Set<String> tachDiaChi(String header) {
            Set<String> kq = new LinkedHashSet<>();
            for (String s : header.split("[,;]")) {
                String ten = UserStore.chuanHoa(s.replaceFirst("^.*<", "").replaceFirst(">.*$", ""));
                if (!ten.isEmpty()) kq.add(ten);
            }
            return kq;
        }
    }

    // ====================================================================================================
    // PHAN 4: TIN NHAN, NHOM
    // ====================================================================================================

    /** [FR10] Tin nhan rieng va tin chung, bang chat_messages (receiver_id NULL = gui cho moi nguoi). */
    public static final class ChatStore {
        private ChatStore() {}

        /** den = "*" la tin gui cho moi nguoi; luc = epoch ms. */
        public record Tin(String tu, String den, long luc, String noiDung) {
            public String dong(String lenh) { return lenh + " " + tu + " " + den + " " + luc + " " + noiDung; }
        }

        private static final String DOC_TIN = "s.username, ISNULL(r.username, '*'), m.sent_at, m.content FROM chat_messages m "
                + "JOIN users s ON s.id = m.sender_id LEFT JOIN users r ON r.id = m.receiver_id WHERE ";
        private static final Database.DocDong<Tin> CACH_DOC =
                rs -> new Tin(rs.getString(1), rs.getString(2), rs.getLong(3), rs.getString(4));

        public static Tin luu(String tu, String den, String noiDung, boolean daGiao) {
            Tin t = new Tin(tu, den, System.currentTimeMillis(), noiDung);
            Database.capNhat("INSERT INTO chat_messages(sender_id, receiver_id, content, sent_at, delivered) VALUES (?,?,?,?,?)",
                    UserStore.idOf(tu), den.equals("*") ? null : UserStore.idOf(den), noiDung, t.luc, daGiao);
            return t;
        }

        /** 100 tin gan nhat, cu truoc moi sau. voiAi = "*" la phong chat chung. */
        public static List<Tin> lichSu(String me, String voiAi) {
            List<Tin> ds = voiAi.equals("*")
                    ? Database.truyVan("SELECT TOP 100 " + DOC_TIN + "m.receiver_id IS NULL ORDER BY m.id DESC", CACH_DOC)
                    : Database.truyVan("SELECT TOP 100 " + DOC_TIN + "(s.username = ? AND r.username = ?) "
                            + "OR (s.username = ? AND r.username = ?) ORDER BY m.id DESC", CACH_DOC, me, voiAi, voiAi, me);
            Collections.reverse(ds);
            return ds;
        }

        /** Tin gui cho `me` luc offline; lay xong danh dau la da giao. */
        public static List<Tin> layTinCho(String me) {
            return Database.giaoDich(() -> {
                List<Tin> ds = Database.truyVan("SELECT " + DOC_TIN + "r.username = ? AND m.delivered = 0 ORDER BY m.id", CACH_DOC, me);
                Database.capNhat("UPDATE chat_messages SET delivered = 1 WHERE delivered = 0 AND receiver_id = ?", UserStore.idOf(me));
                return ds;
            });
        }
    }

    /**
     * [FR11] Nhom chat: bang chat_groups, group_members, group_messages.
     *   - Chi nguoi dang co ten trong group_members moi nhan tin va xem lich su. Roi nhom = xoa dong do.
     *   - Tin cho nguoi offline: moi thanh vien co con tro last_msg_id (tin cuoi da nhan),
     *     khi dang nhap lai thi server gui cac tin co id lon hon con tro.
     * Cac ham doi thanh vien la synchronized de 2 nguoi thao tac cung luc khong lam lech du lieu.
     */
    public static final class GroupStore {
        private GroupStore() {}

        public record Nhom(long id, String ten, List<String> thanhVien) {
            public String dong() { return "GINFO " + id + " " + String.join(",", thanhVien) + " " + ten; }
        }

        /** loai: MSG (tin thuong), NEW (tao nhom), ADD (them nguoi), LEAVE (roi nhom). */
        public record TinNhom(long id, long nhomId, String tu, String loai, String noiDung, long luc) {
            public String dong(String lenh) { return lenh + " " + nhomId + " " + tu + " " + luc + " " + loai + " " + noiDung; }
        }

        /** Ket qua 1 lan doi thanh vien: nhom sau khi doi + cac su kien can bao cho moi nguoi. */
        public record ThayDoi(Nhom nhom, List<TinNhom> suKien) {}

        private static final String COT_TIN = "m.id, m.group_id, s.username, m.kind, m.content, m.sent_at "
                + "FROM group_messages m JOIN users s ON s.id = m.sender_id ";
        private static final Database.DocDong<TinNhom> CACH_DOC = rs -> new TinNhom(
                rs.getLong(1), rs.getLong(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getLong(6));

        // ============================== doc ==============================

        public static Nhom nhom(long id) {
            String ten = Database.motDong("SELECT name FROM chat_groups WHERE id = ?", rs -> rs.getString(1), id);
            return new Nhom(id, ten, Database.truyVan("SELECT u.username FROM group_members gm JOIN users u ON u.id = gm.user_id "
                    + "WHERE gm.group_id = ? ORDER BY gm.joined_at, u.username", rs -> rs.getString(1), id));
        }

        public static List<Nhom> nhomCua(String user) {
            List<Nhom> ds = new ArrayList<>();
            for (long id : Database.truyVan("SELECT group_id FROM group_members WHERE user_id = ? ORDER BY group_id",
                    rs -> rs.getLong(1), UserStore.idOf(user))) ds.add(nhom(id));
            return ds;
        }

        public static boolean laThanhVien(long id, String user) {
            return Database.motDong("SELECT 1 FROM group_members WHERE group_id = ? AND user_id = ?",
                    rs -> true, id, UserStore.idOf(user)) != null;
        }

        /** 100 tin gan nhat, cu truoc moi sau. */
        public static List<TinNhom> lichSu(long id) {
            List<TinNhom> ds = Database.truyVan("SELECT TOP 100 " + COT_TIN + "WHERE m.group_id = ? ORDER BY m.id DESC", CACH_DOC, id);
            Collections.reverse(ds);
            return ds;
        }

        /** Tin nhom chua nhan (toi da 100 tin moi nhat); lay xong day con tro len tin cuoi. */
        public static List<TinNhom> layTinCho(String user) {
            return Database.giaoDich(() -> {
                long uid = UserStore.idOf(user);
                List<TinNhom> ds = Database.truyVan("SELECT TOP 100 " + COT_TIN + "JOIN group_members gm ON gm.group_id = m.group_id "
                        + "AND m.id > gm.last_msg_id WHERE gm.user_id = ? ORDER BY m.id DESC", CACH_DOC, uid);
                Database.capNhat("UPDATE group_members SET last_msg_id = ISNULL((SELECT MAX(m.id) FROM group_messages m "
                        + "WHERE m.group_id = group_members.group_id), 0) WHERE user_id = ?", uid);
                Collections.reverse(ds);
                return ds;
            });
        }

        // ============================== ghi ==============================

        public static synchronized ThayDoi tao(String nguoiTao, String ten, List<String> thanhVien) {
            return Database.giaoDich(() -> {
                long id = Database.them("INSERT INTO chat_groups(name, created_at) VALUES (?,?)", ten, System.currentTimeMillis());
                themThanhVien(id, nguoiTao, 0);
                List<TinNhom> suKien = new ArrayList<>(List.of(luuTin(id, nguoiTao, "NEW", "")));
                suKien.addAll(themNhieu(id, nguoiTao, thanhVien));
                return new ThayDoi(nhom(id), suKien);
            });
        }

        /** null neu `nguoiThem` khong o trong nhom; suKien rong neu khong co ai moi. */
        public static synchronized ThayDoi them(long id, String nguoiThem, List<String> thanhVien) {
            if (!laThanhVien(id, nguoiThem)) return null;
            return Database.giaoDich(() -> {
                List<TinNhom> suKien = themNhieu(id, nguoiThem, thanhVien);
                return new ThayDoi(nhom(id), suKien);
            });
        }

        /** Nguoi moi chi thay tin tu luc duoc them: con tro cua ho dung ngay truoc su kien ADD. */
        private static List<TinNhom> themNhieu(long id, String nguoiThem, List<String> ds) {
            List<String> moi = new ArrayList<>(ds);
            moi.removeIf(ten -> UserStore.idOf(ten) < 0 || laThanhVien(id, ten));
            if (moi.isEmpty()) return List.of();
            TinNhom suKien = luuTin(id, nguoiThem, "ADD", String.join(",", moi));
            for (String ten : moi) themThanhVien(id, ten, suKien.id - 1);
            return List.of(suKien);
        }

        /** null neu khong o trong nhom, hoac nguoi cuoi cung vua roi (nhom bi xoa luon). */
        public static synchronized ThayDoi roi(long id, String user) {
            if (!laThanhVien(id, user)) return null;
            return Database.giaoDich(() -> {
                TinNhom suKien = luuTin(id, user, "LEAVE", "");
                Database.capNhat("DELETE FROM group_members WHERE group_id = ? AND user_id = ?", id, UserStore.idOf(user));
                Nhom conLai = nhom(id);
                if (!conLai.thanhVien.isEmpty()) return new ThayDoi(conLai, List.of(suKien));
                Database.capNhat("DELETE FROM chat_groups WHERE id = ?", id);
                return null;
            });
        }

        /** null neu nguoi gui khong con trong nhom. */
        public static TinNhom dangTin(long id, String user, String noiDung) {
            return laThanhVien(id, user) ? luuTin(id, user, "MSG", noiDung) : null;
        }

        public static void danhDauDaNhan(TinNhom t, List<String> daNhan) {
            for (String ten : daNhan)
                Database.capNhat("UPDATE group_members SET last_msg_id = ? WHERE group_id = ? AND user_id = ? AND last_msg_id < ?",
                        t.id, t.nhomId, UserStore.idOf(ten), t.id);
        }

        private static void themThanhVien(long id, String user, long conTro) {
            Database.capNhat("INSERT INTO group_members(group_id, user_id, joined_at, last_msg_id) VALUES (?,?,?,?)",
                    id, UserStore.idOf(user), System.currentTimeMillis(), conTro);
        }

        private static TinNhom luuTin(long nhomId, String tu, String loai, String noiDung) {
            long luc = System.currentTimeMillis();
            long id = Database.them("INSERT INTO group_messages(group_id, sender_id, kind, content, sent_at) VALUES (?,?,?,?,?)",
                    nhomId, UserStore.idOf(tu), loai, noiDung, luc);
            return new TinNhom(id, nhomId, tu, loai, noiDung, luc);
        }
    }
}
