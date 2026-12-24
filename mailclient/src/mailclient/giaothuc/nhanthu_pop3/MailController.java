// XU LY NUT BAM CUA MAN HINH THU: nhan va doi trang thai thu goi Pop3Client, gui thu goi SmtpClient
package mailclient.giaothuc.nhanthu_pop3;

import java.io.*;
import java.nio.file.Files;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import javax.swing.*;

import mailclient.DuLieu.*;
import mailclient.giaothuc.guithu_smtp.SmtpClient;
import mailclient.ui.MainFrame;

/**
 * Tat ca thao tac voi thu: moi nut bam tren giao dien goi dung 1 ham o day, ham do gui lenh len server (chay nen)
 * roi tai lai danh sach thu.
 */
public class MailController {
    private final MainFrame khung;
    private Pop3Client pop3;
    private SmtpClient smtp;
    private String toi;                                  // ten dang nhap

    public MailController(MainFrame khung) { this.khung = khung; }

    public void batDau(Account tk) {
        pop3 = new Pop3Client(tk);
        smtp = new SmtpClient(tk);
        toi = tk.ten();
    }

    // ============================== tai thu, doi trang thai ==============================

    /** [FR05] Lam moi am tham (sau khi gui thu, khi server bao co thu moi). */
    public void taiLai() {
        Map<String, Mail> daCo = khung.hopThu.daCo();
        khung.chayNen(null, () -> pop3.taiThu(daCo), khung.hopThu::hienThu, null);
    }

    void lamMoi() {
        Map<String, Mail> daCo = khung.hopThu.daCo();
        khung.chayNen("Đang tải thư", () -> pop3.taiThu(daCo), ds -> {
            khung.hopThu.hienThu(ds);
            khung.thongBao("Đã cập nhật");
        }, null);
    }

    private interface Viec { void chay() throws Exception; }

    /** Chay 1 viec tren server, tai lai thu, hien `xong` kem nut Hoan tac neu co. */
    private void lam(String dangLam, Viec viec, String xong, Runnable hoanTac) { lam(dangLam, viec, xong, hoanTac, null); }

    private void lam(String dangLam, Viec viec, String xong, Runnable hoanTac, Consumer<String> khiLoi) {
        Map<String, Mail> daCo = khung.hopThu.daCo();
        khung.chayNen(dangLam, () -> { viec.chay(); return pop3.taiThu(daCo); }, ds -> {
            khung.hopThu.hienThu(ds);
            khung.thongBao(xong, hoanTac == null ? null : "Hoàn tác", hoanTac);
        }, khiLoi);
    }

    /** [FR16] */
    void vaoThungRac(Mail m) {
        lam("Đang chuyển vào thùng rác", () -> pop3.lenh("XMOVE " + m.uid + " TRASH"), "Đã chuyển vào Thùng rác", () -> khoiPhuc(m));
    }
    void khoiPhuc(Mail m)  { lam("Đang khôi phục", () -> pop3.lenh("XRESTORE " + m.uid), "Đã khôi phục thư", null); }
    void donThungRac()     { lam("Đang dọn thùng rác", () -> pop3.lenh("XEMPTYTRASH"), "Đã dọn sạch thùng rác", null); }

    /** [FR07] Xoa vinh vien (DELE + QUIT). */
    void xoaHan(Mail m)    { lam("Đang xóa thư", () -> pop3.xoaThu(m.uid), "Đã xóa thư", null); }

    /** [FR16] luc = 0: bo tam an. */
    void tamAn(Mail m, long luc) {
        String xong = luc == 0 ? "Đã bỏ tạm ẩn" : "Đã tạm ẩn đến " + Mail.gioNgay(luc);
        lam("Đang tạm ẩn", () -> pop3.lenh("XSNOOZE " + m.uid + " " + luc), xong, luc == 0 ? null : () -> tamAn(m, 0));
    }

    /** [FR16] Sao doi ngay tren man hinh, gui len server sau; loi thi doi lai. */
    void ganSao(Mail m) {
        m.coSao = !m.coSao;
        khung.hopThu.veLai();
        Map<String, Mail> daCo = khung.hopThu.daCo();
        String lenh = "XSTAR " + m.uid + " " + (m.coSao ? 1 : 0);
        khung.chayNen(null, () -> { pop3.lenh(lenh); return pop3.taiThu(daCo); }, khung.hopThu::hienThu, lyDo -> {
            m.coSao = !m.coSao;
            khung.hopThu.veLai();
            khung.thongBao("Lỗi: không lưu được dấu sao");
        });
    }

    /** [FR20] Huy hen gio: thu tro ve Thu nhap. */
    void huyHen(Mail m) {
        lam("Đang hủy hẹn giờ", () -> pop3.lenh("XMOVE " + m.uid + " DRAFTS"), "Đã hủy hẹn giờ, thư nằm trong Thư nháp", null);
    }

    // ============================== soan, gui, luu nhap ==============================

    void soanMoi() { khung.soan.mo(new Draft("", "", "", "", "", List.of(), null)); }

    /** [FR07] Tra loi; tatCa = true [FR22]: them moi nguoi trong Den / Cc cua thu goc (tru minh) vao Cc. */
    void traLoi(Mail m, boolean tatCa) {
        String den = Mail.tenNgan(m.cuaMinh() ? m.nguoiNhan : m.nguoiGui);
        Set<String> cc = Draft.tach(tatCa ? Mail.tenNgan(m.nguoiNhan + "," + m.cc) : "");
        cc.removeAll(Draft.tach(den));
        cc.remove(toi);
        String trichDan = m.noiDung.lines().map(d -> "> " + d).collect(Collectors.joining("\n"));
        khung.soan.mo(new Draft(den, String.join(", ", cc), "", themTruoc("Re: ", m.tieuDe),
                "\n\nVào " + m.ngayDai() + ", " + Mail.tenNgan(m.nguoiGui) + " đã viết:\n" + trichDan, List.of(), null));
    }

    /** [FR22] Chuyen tiep ca noi dung lan tep dinh kem. */
    void chuyenTiep(Mail m) {
        String noiDung = "\n\n---------- Thư được chuyển tiếp ----------\nTừ: " + m.nguoiGui + "\nNgày: " + m.ngayDai()
                + "\nTiêu đề: " + m.tieuDeHien() + "\nĐến: " + m.nguoiNhan + "\n\n" + m.noiDung;
        moKemTep(m, new Draft("", "", "", themTruoc("Fwd: ", m.tieuDe), noiDung, List.of(), null));
    }

    void suaNhap(Mail m) { moKemTep(m, new Draft(m.nguoiNhan, m.cc, m.bcc, m.tieuDe, m.noiDung, List.of(), m.uid)); }

    private static String themTruoc(String dau, String tieuDe) {
        return tieuDe.regionMatches(true, 0, dau, 0, dau.length() - 1) ? tieuDe : dau + tieuDe;
    }

    /** Tai het tep dinh kem cua `m` roi moi mo cua so soan thu. */
    private void moKemTep(Mail m, Draft d) {
        if (m.tep.isEmpty()) { khung.soan.mo(d); return; }
        khung.chayNen("Đang tải tệp đính kèm", () -> {
            List<Attachment> tep = new ArrayList<>();
            for (Mail.Tep t : m.tep) tep.add(new Attachment(t.ten(), pop3.taiTep(t.id())));
            return tep;
        }, tep -> khung.soan.mo(new Draft(d.den(), d.cc(), d.bcc(), d.tieuDe(), d.noiDung(), tep, d.uidNhap())), null);
    }

    /** [FR03] Gui thu; guiLuc > 0 la hen gio [FR20]. Gui xong thi bo ban nhap. */
    public void gui(Draft d, long guiLuc) {
        if (d.nguoiNhan().isEmpty()) { khung.thongBao("Hãy nhập người nhận"); return; }
        khung.soan.dangGui(true);
        khung.chayNen(d.tep().isEmpty() ? "Đang gửi thư" : "Đang gửi thư và tệp đính kèm", () -> {
            smtp.guiThu(d, guiLuc);
            try { if (d.uidNhap() != null) pop3.xoaThu(d.uidNhap()); }
            catch (IOException e) { /* thu da gui duoc roi, chi con sot ban nhap: khong bao loi de tranh gui 2 lan */ }
            return null;
        }, ok -> {
            khung.soan.dong();
            khung.thongBao(guiLuc > 0 ? "Thư sẽ được gửi lúc " + Mail.gioNgay(guiLuc)
                    : "Đã gửi thư tới " + String.join(", ", d.nguoiNhan()));
            taiLai();
        }, lyDo -> khung.soan.dangGui(false));
    }

    /** Luu khong duoc (rot mang...) thi mo lai cua so soan, khong de mat noi dung. */
    public void luuNhap(Draft d) {
        lam("Đang lưu thư nháp", () -> smtp.luuNhap(d), "Đã lưu vào Thư nháp", null, lyDo -> khung.soan.mo(d));
    }
    public void huyNhap(String uid) { lam("Đang hủy thư nháp", () -> pop3.xoaThu(uid), "Đã hủy thư nháp", null); }

    // ============================== tep dinh kem ==============================

    /** [FR12] Tai 1 tep ve may. */
    void luuTep(Mail.Tep t) {
        File dich = chonNoiLuu(khung, t.ten());
        if (dich == null) return;
        khung.chayNen("Đang tải " + t.ten(), () -> Files.write(dich.toPath(), pop3.taiTep(t.id())),
                f -> khung.thongBao("Đã lưu " + dich.getName()), null);
    }

    /** Hoi noi luu tep; null neu nguoi dung huy. Dung chung cho thu va chat. */
    public static File chonNoiLuu(JFrame cha, String ten) {
        JFileChooser hop = new JFileChooser();
        hop.setDialogTitle("Lưu tệp");
        hop.setSelectedFile(new File(ten.replaceAll("[\\\\/:*?\"<>|]", "_")));
        if (hop.showSaveDialog(cha) != JFileChooser.APPROVE_OPTION) return null;
        File f = hop.getSelectedFile();
        boolean ghi = !f.exists() || JOptionPane.showConfirmDialog(cha, "\"" + f.getName() + "\" đã tồn tại. Ghi đè?", "Lưu tệp",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
        return ghi ? f : null;
    }
}
