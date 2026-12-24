// CSDL: TIN NHAN rieng va chung
package mailserver.csdl;

import java.util.*;

/** [FR10] Tin nhan rieng va tin chung, bang chat_messages (receiver_id NULL = gui cho moi nguoi). */
public final class ChatStore {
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
