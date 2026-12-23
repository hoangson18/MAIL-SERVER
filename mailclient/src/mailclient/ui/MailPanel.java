package mailclient.ui;

import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import javax.swing.*;
import javax.swing.Timer;

import mailclient.model.*;

/** Man hinh Thu: cot trai = cac thu muc, giua = danh sach thu (MailRow) hoac man hinh doc thu (MailReader). */
class MailPanel extends JPanel {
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
