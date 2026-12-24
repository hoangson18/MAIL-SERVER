// CSDL: NHOM CHAT va tin nhan nhom
package mailserver.csdl;

import java.util.*;

/**
 * [FR11] Nhom chat: bang chat_groups, group_members, group_messages.
 *   - Chi nguoi dang co ten trong group_members moi nhan tin va xem lich su. Roi nhom = xoa dong do.
 *   - Tin cho nguoi offline: moi thanh vien co con tro last_msg_id (tin cuoi da nhan),
 *     khi dang nhap lai thi server gui cac tin co id lon hon con tro.
 * Cac ham doi thanh vien la synchronized de 2 nguoi thao tac cung luc khong lam lech du lieu.
 */
public final class GroupStore {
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
