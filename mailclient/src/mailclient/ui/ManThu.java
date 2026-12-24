package mailclient.ui;

import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.nio.file.Files;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import javax.swing.*;
import javax.swing.Timer;
import javax.swing.filechooser.FileNameExtensionFilter;

import mailclient.Config;
import mailclient.DuLieu.*;
import mailclient.giaothuc.Smtp.*;
import mailclient.giaothuc.Pop3.*;
import mailclient.ui.DoDungChung.*;

/**
 * GIAO DIEN MAN HINH THU.
 *   MailController  bam nut thi lam gi (goi SmtpClient, Pop3Client)
 *   MailPanel       danh sach thu + thu muc      MailRow       ve 1 dong thu
 *   MailReader      doc 1 thu                    ComposePopup  cua so soan thu
 */
public final class ManThu {
    private ManThu() {}

    // ====================================================================================================
    // BAM NUT THI LAM GI
    // ====================================================================================================

    /**
     * Tat ca thao tac voi thu: moi nut bam tren giao dien goi dung 1 ham o day, ham do gui lenh len server (chay nen)
     * roi tai lai danh sach thu.
     */
    static class MailController {
        private final MainFrame khung;
        private Pop3Client pop3;
        private SmtpClient smtp;
        private String toi;                                  // ten dang nhap

        MailController(MainFrame khung) { this.khung = khung; }

        void batDau(Account tk) {
            pop3 = new Pop3Client(tk);
            smtp = new SmtpClient(tk);
            toi = tk.ten();
        }

        // ============================== tai thu, doi trang thai ==============================

        /** [FR05] Lam moi am tham (sau khi gui thu, khi server bao co thu moi). */
        void taiLai() {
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
        void gui(Draft d, long guiLuc) {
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
        void luuNhap(Draft d) {
            lam("Đang lưu thư nháp", () -> smtp.luuNhap(d), "Đã lưu vào Thư nháp", null, lyDo -> khung.soan.mo(d));
        }
        void huyNhap(String uid) { lam("Đang hủy thư nháp", () -> pop3.xoaThu(uid), "Đã hủy thư nháp", null); }

        // ============================== tep dinh kem ==============================

        /** [FR12] Tai 1 tep ve may. */
        void luuTep(Mail.Tep t) {
            File dich = chonNoiLuu(khung, t.ten());
            if (dich == null) return;
            khung.chayNen("Đang tải " + t.ten(), () -> Files.write(dich.toPath(), pop3.taiTep(t.id())),
                    f -> khung.thongBao("Đã lưu " + dich.getName()), null);
        }

        /** Hoi noi luu tep; null neu nguoi dung huy. Dung chung cho thu va chat. */
        static File chonNoiLuu(JFrame cha, String ten) {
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

    // ====================================================================================================
    // VE MAN HINH
    // ====================================================================================================

    /** Man hinh Thu: cot trai = cac thu muc, giua = danh sach thu (MailRow) hoac man hinh doc thu (MailReader). */
    static class MailPanel extends JPanel {
        /** Moi thu muc = ten + hinh + cau hien khi trong + dieu kien loc. Them thu muc moi chi can them 1 dong o day. */
        private enum ThuMuc {
            HOP_THU_DEN("Hộp thư đến", Icons.INBOX, "Hộp thư đến trống", m -> m.isInbox() && !m.isSnoozed()),
            CO_SAO("Có gắn dấu sao", Icons.STAR, "Chưa có thư nào được gắn dấu sao", m -> m.coSao && !m.isTrash()),
            TAM_AN("Đã tạm ẩn", Icons.CLOCK, "Không có thư nào đang được tạm ẩn", Mail::isSnoozed),
            DA_GUI("Đã gửi", Icons.SEND, "Bạn chưa gửi thư nào", Mail::isSent),
            HEN_GIO("Đã lên lịch", Icons.CALENDAR, "Không có thư nào đang chờ gửi", Mail::isScheduled),
            NHAP("Thư nháp", Icons.FILE, "Không có thư nháp nào", Mail::isDraft),
            THUNG_RAC("Thùng rác", Icons.TRASH, "Thùng rác trống", Mail::isTrash);

            final String ten, khiTrong;
            final Icons hinh;
            final Predicate<Mail> dieuKien;
            ThuMuc(String ten, Icons hinh, String khiTrong, Predicate<Mail> dieuKien) {
                this.ten = ten; this.hinh = hinh; this.khiTrong = khiTrong; this.dieuKien = dieuKien;
            }
        }

        private final MainFrame khung;
        private final List<Mail> tatCa = new ArrayList<>();                       // moi thu, moi nhat truoc
        private final DefaultListModel<Mail> dangHien = new DefaultListModel<>(); // thu cua thu muc dang mo, da loc
        private final JList<Mail> danhSach = new JList<>(dangHien);
        private final Map<ThuMuc, NavItem> mucBen = new EnumMap<>(ThuMuc.class);
        private final JPanel thanhBen;
        private final CardLayout the = new CardLayout(), theDanhSach = new CardLayout();
        private final JPanel giua = new JPanel(the), vungDanhSach = new JPanel(theDanhSach);
        private final JLabel soThu = Theme.nhan("", Font.PLAIN, 12, Theme.CHU_PHU), chuTrong = Theme.nhan("", Font.PLAIN, 15, Theme.CHU_PHU);
        private final FlatButton nutDocHet = FlatButton.hinh(Icons.MAIL_READ, "Đánh dấu tất cả đã đọc", this::docHet);
        private final FlatButton nutDonRac = new FlatButton("Dọn sạch thùng rác", null, FlatButton.Kieu.CHU, this::hoiDonRac);
        private final MailReader manDoc;

        private ThuMuc thuMuc = ThuMuc.HOP_THU_DEN;
        private ReadState trangThaiDoc;
        private String tuKhoa = "";
        private int dongRe = -1;                                                  // dong dang re chuot
        private Mail dangDoc;                                                     // null = dang xem danh sach

        MailPanel(MainFrame khung) {
            super(new BorderLayout());
            this.khung = khung;
            manDoc = new MailReader(khung, this);
            setOpaque(false);

            FlatButton nutSoan = new FlatButton("Soạn thư", Icons.EDIT, FlatButton.Kieu.NHAT, khung.thu::soanMoi);
            nutSoan.setPreferredSize(new Dimension(148, 56));
            nutSoan.setMaximumSize(new Dimension(148, 56));
            thanhBen = Theme.cot(Theme.le(8, 8, 8, 12), nutSoan, Theme.cach(16));
            thanhBen.setPreferredSize(new Dimension(256, 0));
            for (ThuMuc t : ThuMuc.values()) {
                NavItem muc = new NavItem(t.hinh, t.ten, () -> mo(t));
                mucBen.put(t, muc);
                thanhBen.add(muc);
            }

            chuTrong.setHorizontalAlignment(SwingConstants.CENTER);
            vungDanhSach.setOpaque(false);
            vungDanhSach.add(Theme.cuon(danhSach), "co");
            vungDanhSach.add(chuTrong, "trong");
            JPanel congCu = Theme.khung(Theme.keDuoi(Theme.le(4, 12, 4, 20)),
                    "West", Theme.hang(FlowLayout.LEFT, 4, FlatButton.hinh(Icons.REFRESH, "Làm mới", khung.thu::lamMoi),
                            nutDocHet, nutDonRac),
                    "East", soThu);
            giua.setOpaque(false);
            giua.add(Theme.khung(null, "North", congCu, "Center", vungDanhSach), "danhsach");
            giua.add(manDoc, "doc");
            add(thanhBen, "West");
            add(Theme.khung(Theme.le(0, 0, 16, 16), "Center", new RoundPanel(Color.WHITE, null, 16, giua)), "Center");

            danhSach.setCellRenderer(new MailRow(this));
            danhSach.setFixedCellHeight(42);
            danhSach.setOpaque(false);
            danhSach.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            MouseAdapter chuot = new MouseAdapter() {
                @Override public void mouseMoved(MouseEvent e) { reVao(dongTai(e)); }
                @Override public void mouseExited(MouseEvent e) { reVao(-1); }
                @Override public void mouseClicked(MouseEvent e) { bamDong(e); }
            };
            danhSach.addMouseListener(chuot);
            danhSach.addMouseMotionListener(chuot);
            new Timer(30_000, e -> { if (dangDoc == null) veLai(); }).start();    // thu tam an het han thi tu hien lai
        }

        // ============================== du lieu ==============================

        void batDau(Account tk, List<Mail> ds) {
            trangThaiDoc = new ReadState(tk.ten(), tk.mayChu());
            tatCa.clear();
            mo(ThuMuc.HOP_THU_DEN);
            hienThu(ds);
        }

        /** `ds` theo thu tu cua server (cu truoc); dang doc thu nao thi giu nguyen thu do. */
        void hienThu(List<Mail> ds) {
            tatCa.clear();
            tatCa.addAll(ds);
            Collections.reverse(tatCa);
            if (dangDoc != null) {
                String uid = dangDoc.uid;
                dangDoc = tatCa.stream().filter(m -> m.uid.equals(uid)).findFirst().orElse(null);
            }
            veLai();
        }

        /** [FR21] Cac thu da tai, de Pop3Client khong phai RETR lai. */
        Map<String, Mail> daCo() { return tatCa.stream().collect(Collectors.toMap(m -> m.uid, m -> m)); }

        /** Loc lai theo thu muc + tu khoa, dem lai cac con so, ve lai man hinh. */
        void veLai() {
            dangHien.clear();
            for (Mail m : tatCa) if (thuMuc.dieuKien.test(m) && (tuKhoa.isEmpty() || m.khop(tuKhoa))) dangHien.addElement(m);
            soThu.setText(dangHien.isEmpty() ? "" : dangHien.size() + " thư");
            nutDonRac.setVisible(thuMuc == ThuMuc.THUNG_RAC && !dangHien.isEmpty());
            chuTrong.setText(tuKhoa.isEmpty() ? thuMuc.khiTrong : "Không tìm thấy thư nào khớp với \"" + tuKhoa + "\"");
            theDanhSach.show(vungDanhSach, dangHien.isEmpty() ? "trong" : "co");

            int chuaDoc = (int) tatCa.stream().filter(this::chuaDoc).count();
            mucBen.forEach((t, muc) -> {
                int tong = (int) tatCa.stream().filter(t.dieuKien).count();
                muc.datSo(t == ThuMuc.HOP_THU_DEN ? chuaDoc : tong, t == ThuMuc.HOP_THU_DEN || t == ThuMuc.NHAP);
                muc.chon(t == thuMuc);
            });
            khung.bang.datSo(DashboardPanel.Muc.THU, chuaDoc);
            nutDocHet.setVisible(thuMuc == ThuMuc.HOP_THU_DEN && chuaDoc > 0);

            if (dangDoc != null) manDoc.hien(dangDoc);
            the.show(giua, dangDoc != null ? "doc" : "danhsach");
        }

        // ============================== mo thu muc, doc thu ==============================

        private void mo(ThuMuc t) {
            thuMuc = t;
            dangDoc = null;
            veLai();
        }

        void moHopThuDen() { mo(ThuMuc.HOP_THU_DEN); }
        void veDanhSach() { dangDoc = null; veLai(); }
        void anHienThanhBen() { thanhBen.setVisible(!thanhBen.isVisible()); }

        /** [FR08] */
        void loc(String tuKhoa) {
            this.tuKhoa = tuKhoa.trim();
            veDanhSach();
        }

        private void doc(Mail m) {
            if (m.isDraft()) { khung.thu.suaNhap(m); return; }
            dangDoc = m;
            trangThaiDoc.danhDau(List.of(m.uid), true);
            veLai();
        }

        // ============================== [FR23] da doc / chua doc ==============================

        boolean chuaDoc(Mail m) { return m.isInbox() && !m.isSnoozed() && !trangThaiDoc.daDoc(m.uid); }

        void danhDau(Mail m, boolean daDoc) {
            trangThaiDoc.danhDau(List.of(m.uid), daDoc);
            veDanhSach();
        }

        private void docHet() {
            trangThaiDoc.danhDau(tatCa.stream().filter(this::chuaDoc).map(m -> m.uid).toList(), true);
            veLai();
        }

        // ============================== chuot tren danh sach ==============================

        boolean dangRe(int dong) { return dong == dongRe; }

        private void reVao(int dong) {
            if (dong == dongRe) return;
            dongRe = dong;
            danhSach.repaint();
        }

        private int dongTai(MouseEvent e) {
            int i = danhSach.locationToIndex(e.getPoint());
            return i >= 0 && danhSach.getCellBounds(i, i).contains(e.getPoint()) ? i : -1;
        }

        /** Cac vung bam cua 1 dong, tu trai sang: sao | mo thu | dong ho (tam an) | thung rac. Chuot phai: menu. */
        private void bamDong(MouseEvent e) {
            int i = dongTai(e), x = e.getX(), rong = danhSach.getWidth();
            if (i < 0) return;
            Mail m = dangHien.get(i);
            if (SwingUtilities.isRightMouseButton(e)) menuDong(m, x, e.getY());
            else if (x < MailRow.X_SAO) khung.thu.ganSao(m);
            else if (x >= rong - MailRow.X_RAC) xoa(m);
            else if (x >= rong - MailRow.X_DONG_HO && tamAnDuoc(m)) menuTamAn(m, danhSach, x, e.getY());
            else doc(m);
        }

        private void menuDong(Mail m, int x, int y) {
            QuickMenu menu = new QuickMenu();
            if (m.isInbox()) menu.muc(chuaDoc(m) ? "Đánh dấu đã đọc" : "Đánh dấu chưa đọc", () -> danhDau(m, chuaDoc(m)));
            if (!m.isDraft()) menu.muc("Trả lời", () -> khung.thu.traLoi(m, false)).muc("Chuyển tiếp", () -> khung.thu.chuyenTiep(m));
            if (m.isScheduled()) menu.muc("Hủy hẹn giờ gửi", () -> khung.thu.huyHen(m));
            if (m.isTrash()) menu.muc("Khôi phục", () -> khung.thu.khoiPhuc(m));
            menu.muc(m.isTrash() ? "Xóa vĩnh viễn" : "Chuyển vào thùng rác", () -> xoa(m)).hien(danhSach, x, y);
        }

        static boolean tamAnDuoc(Mail m) { return m.isInbox() || m.isSent(); }

        /** [FR16] */
        void menuTamAn(Mail m, Component neo, int x, int y) {
            QuickMenu menu = new QuickMenu().tieuDe("Tạm ẩn đến…").mocGio(luc -> { veDanhSach(); khung.thu.tamAn(m, luc); });
            if (m.isSnoozed()) menu.muc("Bỏ tạm ẩn", () -> { veDanhSach(); khung.thu.tamAn(m, 0); });
            menu.hien(neo, x, y);
        }

        /** Lan 1 vao thung rac; da o trong thung rac thi hoi lai roi xoa vinh vien. */
        void xoa(Mail m) {
            if (m.isTrash() && !dongY("Xóa vĩnh viễn thư \"" + m.tieuDeHien() + "\"?")) return;
            veDanhSach();
            if (m.isTrash()) khung.thu.xoaHan(m); else khung.thu.vaoThungRac(m);
        }

        private void hoiDonRac() { if (dongY("Xóa vĩnh viễn tất cả thư trong Thùng rác?")) khung.thu.donThungRac(); }

        private boolean dongY(String cauHoi) {
            return JOptionPane.showConfirmDialog(this, cauHoi + "\nThao tác này không thể hoàn tác.", "Xóa vĩnh viễn",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.OK_OPTION;
        }
    }

    /** Ve 1 dong trong danh sach thu: sao | nguoi gui | tieu de - trich doan | ngay (re chuot thi thay bang dong ho + thung rac). */
    static class MailRow extends JComponent implements ListCellRenderer<Mail> {
        static final int X_SAO = 44, X_RAC = 56, X_DONG_HO = 92;       // ranh gioi cac vung bam (X_RAC, X_DONG_HO tinh tu mep phai)

        private final MailPanel cha;
        private Mail m;
        private boolean re, chuaDoc;

        MailRow(MailPanel cha) { this.cha = cha; }

        @Override public Component getListCellRendererComponent(JList<? extends Mail> ds, Mail m, int dong, boolean chon, boolean focus) {
            this.m = m;
            re = cha.dangRe(dong);
            chuaDoc = cha.chuaDoc(m);
            return this;
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = Theme.muot(g0);
            int w = getWidth(), h = getHeight();
            g.setColor(chuaDoc || re ? Color.WHITE : Theme.NEN_PHU);
            g.fillRect(0, 0, w, h);
            g.setColor(re ? Theme.VIEN : Theme.KE);
            g.fillRect(0, h - 1, w, 1);
            (m.coSao ? Icons.STAR_FILLED : Icons.STAR).ve(g, 14, 12, 18, m.coSao ? Theme.VANG : new Color(0xC4C7C5));

            int mepPhai = re ? veNut(g, w) : veNgay(g, w, h);

            g.setFont(Theme.font(chuaDoc ? Font.BOLD : Font.PLAIN, 14));
            FontMetrics fm = g.getFontMetrics();
            Color mauChu = chuaDoc ? Theme.CHU : new Color(0x444746);
            g.setColor(m.isDraft() ? Theme.DO : mauChu);
            Theme.chu(g, Theme.vua(nguoi(), fm, 190), 48, h);

            g.setColor(mauChu);
            int x = 250, rongTieuDe = Theme.chu(g, Theme.vua(m.tieuDeHien(), fm, mepPhai - x), x, h);
            if (m.trichDoan.isEmpty() || mepPhai - x - rongTieuDe < 50) { g.dispose(); return; }
            g.setFont(Theme.font(Font.PLAIN, 14));
            g.setColor(Theme.CHU_PHU);
            Theme.chu(g, Theme.vua("  -  " + m.trichDoan, g.getFontMetrics(), mepPhai - x - rongTieuDe), x + rongTieuDe, h);
            g.dispose();
        }

        private String nguoi() {
            if (m.isDraft()) return "Bản nháp";
            if (!m.cuaMinh()) return Mail.tenNgan(m.nguoiGui);
            String den = Mail.tenNgan(m.nguoiNhan);
            return "Đến: " + (den.isEmpty() ? "(chưa có người nhận)" : den);
        }

        /** Tra ve mep phai con lai cho tieu de. */
        private int veNut(Graphics2D g, int w) {
            Icons.TRASH.ve(g, w - 44, 11, 20, Theme.CHU_PHU);
            if (!MailPanel.tamAnDuoc(m)) return w - X_RAC;
            Icons.CLOCK.ve(g, w - 80, 11, 20, Theme.CHU_PHU);
            return w - X_DONG_HO;
        }

        private int veNgay(Graphics2D g, int w, int h) {
            long moc = m.isScheduled() ? m.guiLuc : m.isSnoozed() ? m.anDen : 0;
            String ngay = moc > 0 ? Mail.gioNgay(moc) : m.ngayNgan();
            g.setFont(Theme.font(chuaDoc ? Font.BOLD : Font.PLAIN, 12));
            g.setColor(moc > 0 ? Theme.XANH : chuaDoc ? Theme.CHU : Theme.CHU_PHU);
            int x = w - 20 - g.getFontMetrics().stringWidth(ngay);
            Theme.chu(g, ngay, x, h);
            if (m.tep.isEmpty()) return x - 16;
            Icons.ATTACH.ve(g, x - 24, 13, 16, Theme.CHU_PHU);
            return x - 32;
        }
    }

    /** [FR07] Man hinh doc 1 thu: thanh nut, tieu de, nguoi gui, noi dung, tep dinh kem, cac nut tra loi. */
    static class MailReader extends JPanel {
        private MainFrame khung;
        private MailPanel cha;
        private Mail thu;                                        // thu dang doc

        private final JTextArea tieuDe = Theme.vanBan("", 22, Theme.CHU), noiDung = Theme.vanBan("", 14, Theme.CHU);
        private final JLabel thuMuc = Theme.nhan("", Font.PLAIN, 12, Theme.CHU_PHU);
        private final JLabel ten = Theme.nhan("", Font.BOLD, 14, Theme.CHU), diaChi = Theme.nhan("", Font.PLAIN, 12, Theme.CHU_PHU);
        private final JLabel den = Theme.nhan("", Font.PLAIN, 12, Theme.CHU_PHU), ngay = Theme.nhan("", Font.PLAIN, 12, Theme.CHU_PHU);
        private final JPanel tep = Theme.cot(Theme.le(20, 52, 0, 0));
        private final FlatButton nutXoa = FlatButton.hinh(Icons.TRASH, "", () -> cha.xoa(thu));
        private final FlatButton nutSao = FlatButton.hinh(Icons.STAR, "Gắn / bỏ dấu sao", () -> khung.thu.ganSao(thu));
        private final FlatButton nutTamAn = FlatButton.hinh(Icons.CLOCK, "Tạm ẩn", this::tamAn);
        private final FlatButton nutChuaDoc = FlatButton.hinh(Icons.MAIL, "Đánh dấu chưa đọc", () -> cha.danhDau(thu, false));
        private final FlatButton nutKhoiPhuc = new FlatButton("Khôi phục", null, FlatButton.Kieu.CHU, () -> khung.thu.khoiPhuc(thu));
        private final FlatButton nutHuyHen = new FlatButton("Hủy hẹn giờ gửi", null, FlatButton.Kieu.CHU, () -> khung.thu.huyHen(thu));
        private final FlatButton nutTatCa = new FlatButton("Trả lời tất cả", Icons.REPLY_ALL, FlatButton.Kieu.VIEN,
                () -> khung.thu.traLoi(thu, true));

        MailReader(MainFrame khung, MailPanel cha) {
            super(new BorderLayout());
            this.khung = khung;
            this.cha = cha;
            setOpaque(false);

            JPanel nut = Theme.hang(FlowLayout.LEFT, 2, FlatButton.hinh(Icons.BACK, "Quay lại", cha::veDanhSach), nutXoa, nutTamAn,
                    nutSao, FlatButton.hinh(Icons.REPLY, "Trả lời", () -> khung.thu.traLoi(thu, false)), nutChuaDoc, nutKhoiPhuc, nutHuyHen);
            nut.setBorder(Theme.le(4, 12, 4, 12));
            add(nut, "North");

            thuMuc.setBorder(Theme.le(2, 8, 2, 8));
            diaChi.setBorder(Theme.le(0, 6, 0, 0));
            JPanel nhanThuMuc = Theme.hang(FlowLayout.LEFT, 12, new RoundPanel(new Color(0xE8EAED), null, 8, thuMuc));
            nhanThuMuc.setBorder(Theme.le(6, 0, 0, 0));
            JComponent avatar = Theme.hinh(52, 40, g -> Theme.avatar(g, ten.getText(), 0, 0, 40, false));

            JPanel traLoi = Theme.hang(FlowLayout.LEFT, 0,
                    new FlatButton("Trả lời", Icons.REPLY, FlatButton.Kieu.VIEN, () -> khung.thu.traLoi(thu, false)),
                    Box.createHorizontalStrut(8),
                    nutTatCa, Box.createHorizontalStrut(8),
                    new FlatButton("Chuyển tiếp", Icons.FORWARD, FlatButton.Kieu.VIEN, () -> khung.thu.chuyenTiep(thu)));
            traLoi.setBorder(Theme.le(28, 52, 24, 0));

            Page trang = new Page(Theme.le(8, 28, 8, 28));
            trang.add(Theme.khung(Theme.le(0, 0, 18, 0), "Center", tieuDe, "East", nhanThuMuc));
            trang.add(Theme.khung(null, "West", avatar, "East", ngay,
                    "Center", Theme.cot(null, Theme.hang(FlowLayout.LEFT, 0, ten, diaChi), den)));
            trang.add(Theme.khung(Theme.le(16, 52, 0, 0), "Center", noiDung));
            trang.add(tep);
            trang.add(traLoi);
            add(Theme.cuon(trang), "Center");
        }

        private void tamAn() { cha.menuTamAn(thu, nutTamAn, 0, nutTamAn.getHeight()); }

        void hien(Mail m) {
            boolean thuKhac = thu == null || !thu.uid.equals(m.uid);
            thu = m;
            tieuDe.setText(Theme.thayEmoji(m.tieuDeHien()));
            thuMuc.setText(switch (m.hopThu) {
                case "SENT" -> "Đã gửi";
                case "TRASH" -> "Thùng rác";
                case "SCHEDULED" -> "Đã lên lịch";
                default -> "Hộp thư đến";
            });
            ten.setText(m.cuaMinh() ? "Tôi" : Mail.tenNgan(m.nguoiGui));
            diaChi.setText("<" + m.nguoiGui + ">");
            den.setText("tới " + (m.cuaMinh() ? Mail.tenNgan(m.nguoiNhan) : "tôi")
                    + (m.cc.isEmpty() ? "" : "   •   Cc: " + Mail.tenNgan(m.cc))
                    + (m.bcc.isEmpty() ? "" : "   •   Bcc: " + Mail.tenNgan(m.bcc)));
            ngay.setText(m.isScheduled() ? "Sẽ gửi lúc " + Mail.gioNgay(m.guiLuc) : m.ngayDai());
            if (thuKhac) {
                noiDung.setText(Theme.thayEmoji(m.noiDung));
                noiDung.setCaretPosition(0);
            }

            nutXoa.setToolTipText(m.isTrash() ? "Xóa vĩnh viễn" : "Chuyển vào thùng rác");
            nutSao.doiHinh(m.coSao ? Icons.STAR_FILLED : Icons.STAR, m.coSao ? Theme.VANG : Theme.CHU_PHU);
            nutTamAn.setVisible(MailPanel.tamAnDuoc(m));
            nutChuaDoc.setVisible(m.isInbox());
            nutKhoiPhuc.setVisible(m.isTrash());
            nutHuyHen.setVisible(m.isScheduled());
            nutTatCa.setVisible((m.nguoiNhan + m.cc).contains(","));             // chi co nghia khi thu gui cho nhieu nguoi

            tep.removeAll();
            if (!m.tep.isEmpty()) tep.add(Theme.nhan(m.tep.size() + " tệp đính kèm", Font.BOLD, 13, Theme.CHU_PHU));
            for (Mail.Tep t : m.tep) {
                tep.add(Theme.cach(6));
                tep.add(new OTep(t));
            }
            revalidate();
            repaint();
        }

        /** [FR12] 1 tep dinh kem: ten, dung luong; bam vao de tai ve. */
        private final class OTep extends PaintButton {
            private final String tenTep, dungLuong;

            OTep(Mail.Tep t) {
                super(0, 40, () -> khung.thu.luuTep(t));
                tenTep = t.ten();
                dungLuong = Mail.coChu(t.kichThuoc());
                setToolTipText("Tải xuống " + tenTep);
                Dimension d = new Dimension(Math.min(380, 118 + rong(tenTep, 13) + rong(dungLuong, 12)), 40);
                setPreferredSize(d);
                setMaximumSize(d);
            }

            private int rong(String s, int co) { return getFontMetrics(Theme.font(Font.PLAIN, co)).stringWidth(s); }

            @Override protected void ve(Graphics2D g, int w, int h) {
                g.setColor(reChuot ? Theme.NEN_PHU : Color.WHITE);
                g.fillRoundRect(0, 0, w - 1, h - 1, 20, 20);
                g.setColor(Theme.VIEN);
                g.drawRoundRect(0, 0, w - 1, h - 1, 20, 20);
                Icons.ATTACH.ve(g, 12, 11, 18, Theme.CHU_PHU);
                Icons.DOWNLOAD.ve(g, w - 34, 10, 20, reChuot ? Theme.XANH : Theme.CHU_PHU);
                int xCo = w - 44 - rong(dungLuong, 12);
                g.setFont(Theme.font(Font.PLAIN, 12));
                g.setColor(Theme.CHU_PHU);
                Theme.chu(g, dungLuong, xCo, h);
                g.setFont(Theme.font(Font.PLAIN, 13));
                g.setColor(Theme.CHU);
                Theme.chu(g, Theme.vua(tenTep, g.getFontMetrics(), xCo - 48), 38, h);
            }
        }
    }

    /** [FR03][FR04] Cua so "Thu moi" noi o goc duoi ben phai: nguoi nhan, tieu de, noi dung, tep dinh kem, hang nut cong cu. */
    static class ComposePopup extends JPanel {
        enum Co { THUONG, THU_NHO, PHONG_TO }

        private static final int BONG = 8;                                   // vien do bong quanh cua so
        private static final Color XANH_DAM_HON = new Color(0x0B4CBB);

        private final MainFrame khung;
        private Co co = Co.THUONG;
        private String uidNhap;                                              // thu nhap dang sua, null = thu moi
        private final List<Attachment> tep = new ArrayList<>();

        private final HintField den = new HintField(""), cc = new HintField(""), bcc = new HintField(""), tieuDe = new HintField("Tiêu đề");
        private final JTextArea noiDung = new JTextArea();
        private final JLabel tenCuaSo = Theme.nhan("", Font.BOLD, 14, new Color(0x041E49));
        private final JPanel dongCc = dong("Cc", cc, null), dongBcc = dong("Bcc", bcc, null);
        private final JLabel moCc = lienKet("Cc", dongCc), moBcc = lienKet("Bcc", dongBcc);
        private final JPanel dsTep = Theme.cot(null), than, chan;
        private final JScrollPane cuonTep = Theme.cuon(dsTep);
        private final NuaNut nutGui = new NuaNut("Gửi", 66, () -> gui(0)), nutMuiTen = new NuaNut("", 32, this::menuGui);
        private final FlatButton nutThuNho = nutNho(Icons.MINIMIZE, () -> doiCo(co == Co.THU_NHO ? Co.THUONG : Co.THU_NHO));
        private final FlatButton nutPhongTo = nutNho(Icons.EXPAND, () -> doiCo(co == Co.PHONG_TO ? Co.THUONG : Co.PHONG_TO));
        private final FlatButton nutDong = nutNho(Icons.CLOSE, this::luuVaDong);

        ComposePopup(MainFrame khung) {
            super(new BorderLayout());
            this.khung = khung;
            setOpaque(false);
            setBorder(Theme.le(BONG, BONG, BONG, BONG));
            setVisible(false);

            nutDong.setToolTipText("Lưu & đóng");
            JPanel dau = Theme.khung(Theme.le(5, 16, 5, 8), "Center", tenCuaSo,
                    "East", Theme.hang(FlowLayout.RIGHT, 0, nutThuNho, nutPhongTo, nutDong));
            dau.setOpaque(true);
            dau.setBackground(Theme.NEN_PHU);
            dau.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { if (co == Co.THU_NHO) doiCo(Co.THUONG); }
            });

            noiDung.setLineWrap(true);
            noiDung.setWrapStyleWord(true);
            noiDung.setBorder(Theme.le(12, 16, 10, 16));
            noiDung.getInputMap().put(KeyStroke.getKeyStroke("control ENTER"), "gui");
            noiDung.getActionMap().put("gui", new AbstractAction() {
                @Override public void actionPerformed(ActionEvent e) { gui(0); }
            });
            cuonTep.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.KE));
            than = Theme.khung(null, "North", Theme.cot(null, dong("Đến", den, Theme.hang(FlowLayout.RIGHT, 10, moCc, moBcc)), dongCc, dongBcc,
                    dong("", tieuDe, null)), "Center", Theme.cuon(noiDung), "South", cuonTep);

            nutGui.setToolTipText("Gửi (Ctrl+Enter)");
            chan = Theme.khung(Theme.le(8, 12, 12, 10), "Center", thanhCongCu(),
                    "East", FlatButton.hinh(Icons.TRASH, "Hủy thư nháp", this::huy));
            add(new RoundPanel(Color.WHITE, null, 16, Theme.khung(null, "North", dau, "Center", than, "South", chan)));
        }

        // ============================== dung giao dien ==============================

        /** Hang nut o chan cua so. Them tien ich moi: them 1 dong nut(...) o day. */
        private JPanel thanhCongCu() {
            FlatButton[] nut = new FlatButton[2];                            // 2 nut nay mo menu ngay phia tren chinh no
            nut[0] = nut(Icons.EMOJI, "Chèn biểu tượng cảm xúc", () -> QuickMenu.emoji(nut[0], this::chen));
            nut[1] = nut(Icons.CALENDAR, "Hẹn giờ gửi", () -> menuHenGio(nut[1]));
            return Theme.hang(FlowLayout.LEFT, 2, Theme.hang(FlowLayout.LEFT, 0, nutGui, Box.createHorizontalStrut(1), nutMuiTen),
                    Box.createHorizontalStrut(6),
                    nut(Icons.ATTACH, "Đính kèm tệp (tối đa 10 MB)", () -> chonTep(false)),
                    nut(Icons.IMAGE, "Đính kèm ảnh", () -> chonTep(true)),
                    nut(Icons.LINK, "Chèn đường liên kết", this::chenLienKet),
                    nut[0],
                    nut(Icons.PEN, "Chèn chữ ký", this::chenChuKy),
                    nut[1]);
        }

        private static FlatButton nut(Icons hinh, String goiY, Runnable khiBam) { return FlatButton.hinh(hinh, goiY, 34, 20, khiBam); }
        private static FlatButton nutNho(Icons hinh, Runnable khiBam) { return FlatButton.hinh(hinh, "", 30, 16, khiBam); }

        /** 1 dong nhap: nhan xam ben trai, o nhap, (co the) thanh phan ben phai. */
        private static JPanel dong(String nhan, JComponent o, JComponent phai) {
            JLabel l = Theme.nhan(nhan, Font.PLAIN, 14, Theme.CHU_PHU);
            l.setPreferredSize(new Dimension(nhan.isEmpty() ? 0 : 44, 20));
            JPanel p = Theme.khung(BorderFactory.createCompoundBorder(Theme.le(0, 16, 0, 0), Theme.keDuoi(null)), "West", l, "Center", o);
            if (phai != null) p.add(Theme.giua(phai), "East");
            p.setPreferredSize(new Dimension(10, 42));
            return p;
        }

        /** Chu "Cc" / "Bcc" bam vao thi hien dong nhap tuong ung. */
        private static JLabel lienKet(String chu, JPanel dong) {
            JLabel l = Theme.nhan(chu, Font.PLAIN, 14, Theme.CHU_PHU);
            l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            l.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    dong.setVisible(true);
                    l.setVisible(false);
                    dong.getComponent(1).requestFocusInWindow();            // o nhap
                }
            });
            return l;
        }

        // ============================== mo, dong, doi co ==============================

        void mo(Draft d) {
            uidNhap = d.uidNhap();
            den.setText(d.den());
            cc.setText(d.cc());
            bcc.setText(d.bcc());
            tieuDe.setText(d.tieuDe());
            noiDung.setText(d.noiDung());
            noiDung.setCaretPosition(0);
            tep.clear();
            tep.addAll(d.tep());
            veTep();
            dongCc.setVisible(!d.cc().isEmpty());
            dongBcc.setVisible(!d.bcc().isEmpty());
            moCc.setVisible(d.cc().isEmpty());
            moBcc.setVisible(d.bcc().isEmpty());
            tenCuaSo.setText(d.tieuDe().isEmpty() ? "Thư mới" : d.tieuDe());
            dangGui(false);
            setVisible(true);
            doiCo(Co.THUONG);
        }

        void dong() { setVisible(false); }
        Co co() { return co; }

        private void doiCo(Co moi) {
            co = moi;
            than.setVisible(co != Co.THU_NHO);
            chan.setVisible(co != Co.THU_NHO);
            nutThuNho.setToolTipText(co == Co.THU_NHO ? "Mở lại" : "Thu nhỏ");
            nutPhongTo.setToolTipText(co == Co.PHONG_TO ? "Thu nhỏ cửa sổ" : "Phóng to");
            khung.xepLopNoi();
            revalidate();
            if (co != Co.THU_NHO) SwingUtilities.invokeLater(() -> (den.getText().isEmpty() ? den : noiDung).requestFocusInWindow());
        }

        // ============================== gui, luu, huy ==============================

        private Draft docO() {
            return new Draft(den.getText().trim(), cc.getText().trim(), bcc.getText().trim(), tieuDe.getText().trim(),
                    noiDung.getText(), List.copyOf(tep), uidNhap);
        }

        /** guiLuc = 0: gui ngay. */
        private void gui(long guiLuc) { if (nutGui.isEnabled()) khung.thu.gui(docO(), guiLuc); }

        /** Khoa nut Gui trong luc cho server, tranh bam 2 lan thanh 2 thu. */
        void dangGui(boolean dang) {
            nutGui.chu = dang ? "Đang gửi" : "Gửi";
            nutGui.setEnabled(!dang);
            nutMuiTen.setEnabled(!dang);
            repaint();
        }

        /** Nut X: co noi dung thi luu nhap, nhap da bi xoa het chu thi bo luon. Dang gui thi chi dong cua so. */
        void luuVaDong() {
            Draft d = docO();
            dong();
            if (!nutGui.isEnabled()) return;
            if (!d.trong()) khung.thu.luuNhap(d);
            else if (uidNhap != null) khung.thu.huyNhap(uidNhap);
        }

        private void huy() {
            dong();
            if (uidNhap != null) khung.thu.huyNhap(uidNhap); else khung.thongBao("Đã hủy thư nháp");
        }

        private void menuGui() {
            new QuickMenu().muc("Gửi  (Ctrl+Enter)", () -> gui(0)).muc("Hẹn giờ gửi…", () -> menuHenGio(nutMuiTen)).hienPhiaTren(nutGui);
        }

        /** [FR20] */
        private void menuHenGio(Component neo) { new QuickMenu().tieuDe("Hẹn giờ gửi").mocGio(this::gui).hienPhiaTren(neo); }

        // ============================== [FR04] tien ich soan thao ==============================

        private void chen(String chu) {
            noiDung.replaceSelection(chu);
            noiDung.requestFocusInWindow();
        }

        private void chenLienKet() {
            String url = JOptionPane.showInputDialog(this, "Dán đường liên kết:", "Chèn đường liên kết", JOptionPane.PLAIN_MESSAGE);
            if (url != null) chen(url.trim());
        }

        private void chenChuKy() {
            noiDung.append("\n\n-- \n" + khung.taiKhoan().ten());
            noiDung.requestFocusInWindow();
        }

        // ============================== [FR12] tep dinh kem ==============================

        private void chonTep(boolean chiAnh) {
            JFileChooser hop = new JFileChooser();
            hop.setMultiSelectionEnabled(true);
            hop.setDialogTitle(chiAnh ? "Chọn ảnh để đính kèm" : "Chọn tệp để đính kèm");
            if (chiAnh) hop.setFileFilter(new FileNameExtensionFilter("Ảnh", "png", "jpg", "jpeg", "gif", "bmp", "webp"));
            if (hop.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
            for (File f : hop.getSelectedFiles()) {
                if (docO().tongTep() + f.length() > Config.TEP_THU_TOI_DA) {
                    khung.thongBao("Không thể đính kèm \"" + f.getName() + "\": tổng dung lượng tối đa 10 MB");
                    continue;
                }
                try {
                    tep.add(new Attachment(f.getName(), Files.readAllBytes(f.toPath())));
                } catch (IOException e) {
                    khung.thongBao("Không đọc được tệp \"" + f.getName() + "\"");
                }
            }
            veTep();
        }

        private void veTep() {
            dsTep.removeAll();
            for (Attachment t : tep) {
                FlatButton nutBo = FlatButton.hinh(Icons.CLOSE, "Bỏ tệp này", 28, 14, () -> { tep.remove(t); veTep(); });
                JLabel ten = Theme.nhan(t.ten(), Font.PLAIN, 13, Theme.CHU);
                ten.setBorder(Theme.le(0, 0, 0, 8));
                JLabel dungLuong = Theme.nhan(Mail.coChu(t.duLieu().length), Font.PLAIN, 12, Theme.CHU_PHU);
                dsTep.add(Theme.khung(Theme.le(2, 16, 2, 8), "West", ten, "Center", dungLuong, "East", nutBo));
            }
            cuonTep.setVisible(!tep.isEmpty());
            cuonTep.setPreferredSize(new Dimension(10, Math.min(tep.size() * 32, 96) + 1));
            revalidate();
            repaint();
        }

        // ============================== ve ==============================

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = Theme.muot(g0);
            g.setColor(new Color(0, 0, 0, 10));
            for (int le = 0; le < BONG; le++)
                g.fillRoundRect(le, le + 2, getWidth() - 2 * le, getHeight() - 2 * le, 24 - le, 24 - le);
            g.dispose();
        }

        /** Nut Gui gom 2 nua: ben trai co chu (gui ngay), ben phai la mui ten (mo menu). */
        private static final class NuaNut extends PaintButton {
            private String chu;

            NuaNut(String chu, int rong, Runnable khiBam) {
                super(rong, 38, khiBam);
                this.chu = chu;
            }

            @Override protected void ve(Graphics2D g, int w, int h) {
                boolean trai = w > 40;
                g.setColor(!isEnabled() ? Theme.VIEN : reChuot ? XANH_DAM_HON : Theme.XANH);
                g.fillRoundRect(trai ? 0 : -h, 0, w + h, h, h, h);                          // phan thua ra ngoai o tu bi cat
                g.setColor(isEnabled() ? Color.WHITE : Theme.CHU_PHU);
                g.setFont(Theme.font(Font.BOLD, trai && !isEnabled() ? 12 : 14));
                if (trai) Theme.chu(g, chu, (w - g.getFontMetrics().stringWidth(chu)) / 2 + 2, h);
                else Icons.ARROW_DOWN.ve(g, 5, 9, 20, g.getColor());
            }
        }
    }
}
