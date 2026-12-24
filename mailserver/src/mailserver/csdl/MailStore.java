// CSDL: THU (luu, liet ke, xoa, dau sao, tam an, hen gio)
package mailserver.csdl;

import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Doc / ghi thu trong bang mails va attachments. Moi thu nam trong 1 hop thu (mailboxes) cua 1 nguoi dung,
 * nen gui 1 thu cho 3 nguoi = 3 ban trong INBOX + 1 ban trong SENT cua nguoi gui.
 */
public final class MailStore {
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
