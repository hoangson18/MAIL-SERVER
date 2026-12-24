// CSDL: TAI KHOAN (dang ky, dang nhap, bam mat khau PBKDF2)
package mailserver.csdl;

import java.io.IOException;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.regex.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import mailserver.Config;

/** Tai khoan nguoi dung (bang users). Mat khau luu dang bam PBKDF2 + salt, khong bao gio luu nguyen van. */
public class UserStore {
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
