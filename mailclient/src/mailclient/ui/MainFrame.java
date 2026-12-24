package mailclient.ui;

import java.awt.*;
import java.awt.event.*;
import java.util.Map;
import java.util.concurrent.*;
import java.util.function.Consumer;
import javax.swing.*;

import mailclient.Config;
import mailclient.DuLieu.*;
import mailclient.giaothuc.dangnhap_pop3.AuthPanel;
import mailclient.giaothuc.guithu_smtp.ComposePopup;
import mailclient.giaothuc.nhanthu_pop3.MailController;
import mailclient.giaothuc.nhanthu_pop3.MailPanel;
import mailclient.giaothuc.nhanthu_pop3.Pop3Client;
import mailclient.giaothuc.nhantin_tcp.ChatPanel;
import mailclient.ui.DoDungChung.*;

/**
 * Cua so chinh: AuthPanel (dang nhap) -> DashboardPanel (Thu | Chat | Nhom).
 * Cua so soan thu va thong bao noi (Toast) nam o lop tren cung. Moi viec dung toi mang deu di qua chayNen().
 */
public class MainFrame extends JFrame {
    private static final int RONG_SOAN = 556, CAO_SOAN = 580;

    public final MailController thu = new MailController(this);
    public final MailPanel hopThu = new MailPanel(this);
    public final ComposePopup soan = new ComposePopup(this);
    public final ChatPanel chat = new ChatPanel(this);
    public final DashboardPanel bang = new DashboardPanel(this);
    private final AuthPanel dangNhap = new AuthPanel(this);
    private final Toast toast = new Toast();
    private final CardLayout the = new CardLayout();
    private final JPanel goc = new JPanel(the);

    private Account taiKhoan;            // null = chua dang nhap
    private int phien;                   // tang moi lan dang nhap / dang xuat, de bo ket qua cua viec nen da cu

    public MainFrame() {
        super("QSMAIL Client" + (Config.TEST == null ? "" : " - TEST"));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setIconImages(java.util.List.of(Theme.bieuTuong(16), Theme.bieuTuong(32), Theme.bieuTuong(64)));
        goc.add(dangNhap, "dangnhap");
        goc.add(bang, "bang");
        setContentPane(goc);
        getLayeredPane().add(soan, JLayeredPane.POPUP_LAYER);
        getLayeredPane().add(toast, JLayeredPane.DRAG_LAYER);
        getRootPane().addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { xepLopNoi(); }
        });
        Rectangle man = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();      // tru thanh taskbar
        setSize(Math.min(1280, man.width), Math.min(800, man.height));
        setMinimumSize(new Dimension(960, 620));
        setLocationByPlatform(true);         // he dieu hanh xep moi cua so lech nhau mot chut, mo nhieu client van thay du
        addWindowListener(new WindowAdapter() {
            @Override public void windowOpened(WindowEvent e) {             // man hinh nho: keo vao cho khoi lo ra ngoai
                int x = Math.min(getX(), man.x + man.width - getWidth()), y = Math.min(getY(), man.y + man.height - getHeight());
                if (x < getX() || y < getY()) setLocation(x, y);
            }
        });
    }

    public Account taiKhoan() { return taiKhoan; }

    // ============================== viec nen + thong bao ==============================

    /**
     * Chay `viec` (goi mang) tren luong nen bang SwingWorker de giao dien khong bi treo, xong thi goi `xong` tren
     * luong giao dien. Co loi thi goi `khiLoi` (neu co) kem ly do. dangLam = null: chay am tham, khong hien thong bao.
     */
    public <T> void chayNen(String dangLam, Callable<T> viec, Consumer<T> xong, Consumer<String> khiLoi) {
        int phienLuc = phien;
        if (dangLam != null) baoDangLam(dangLam + "...");
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return viec.call(); }

            @Override protected void done() {
                if (phienLuc != phien) return;                        // da dang xuat trong luc cho
                try {
                    xong.accept(get());
                } catch (InterruptedException | ExecutionException e) {
                    String lyDo = String.valueOf(e.getCause() == null ? e.getMessage() : e.getCause().getMessage());
                    if (dangLam != null) baoLoi(lyDo);
                    if (khiLoi != null) khiLoi.accept(lyDo);
                }
            }
        }.execute();
    }

    private void baoDangLam(String chu) { if (taiKhoan == null) dangNhap.dangXuLy(chu); else thongBao(chu); }
    private void baoLoi(String chu)     { if (taiKhoan == null) dangNhap.baoLoi(chu); else thongBao("Lỗi: " + chu); }

    public void thongBao(String chu) { thongBao(chu, null, null); }

    /** Thong bao goc duoi, co the kem nut bam (vd "Hoàn tác"). */
    public void thongBao(String chu, String chuNut, Runnable khiBam) {
        toast.hien(chu, chuNut, khiBam);
        xepLopNoi();
    }

    /** Dat lai vi tri cua so soan thu va thong bao theo kich thuoc cua so. */
    public void xepLopNoi() {
        int w = getLayeredPane().getWidth(), h = getLayeredPane().getHeight(), cao = Math.min(CAO_SOAN, h - 72);
        switch (soan.co()) {
            case THU_NHO -> soan.setBounds(w - RONG_SOAN - 12, h - 50, RONG_SOAN, 56);
            case PHONG_TO -> { int rong = Math.min(w - 120, 960); soan.setBounds((w - rong) / 2, 54, rong, h - 90); }
            default -> soan.setBounds(w - RONG_SOAN - 12, h - cao + 6, RONG_SOAN, cao);
        }
        toast.setLocation(24, h - toast.getHeight() - 56);
    }

    // ============================== tai khoan ==============================

    /** [FR02] Dang nhap duoc = tai duoc hop thu qua POP3. Sau do moi mo kenh chat. */
    public void dangNhap(Account tk) {
        chayNen("Đang đăng nhập", () -> new Pop3Client(tk).taiThu(Map.of()), ds -> {
            taiKhoan = tk;
            phien++;
            dangNhap.nho(tk);
            dangNhap.dien(tk.ten(), "");
            thu.batDau(tk);
            hopThu.batDau(tk, ds);
            bang.datTen(tk.ten());
            bang.mo(DashboardPanel.Muc.THU);
            the.show(goc, "bang");
            thongBao("Xin chào " + tk.ten() + " — " + ds.size() + " thư trong hộp thư");
            chat.dieuKhien.batDau(tk);
        }, null);
    }

    public void dangXuat() {
        phien++;
        taiKhoan = null;
        chat.dieuKhien.ketThuc();
        soan.dong();
        toast.setVisible(false);
        the.show(goc, "dangnhap");
    }

    /** [FR01] */
    public void dangKy(Account tk) {
        chayNen("Đang đăng ký", () -> { Pop3Client.dangKy(tk); return null; }, ok -> {
            dangNhap.dien(tk.ten(), "");
            dangNhap.thongTin("Đăng ký thành công! Hãy nhập mật khẩu để đăng nhập.");
        }, null);
    }

    /** [FR14] */
    public void quenMatKhau(Account tk) {
        chayNen("Đang cấp lại mật khẩu", () -> { Pop3Client.quenMatKhau(tk); return null; }, ok -> {
            dangNhap.dien(tk.ten(), "Admin123");
            dangNhap.thongTin("Mật khẩu cấp cho bạn là: Admin123 (hãy đổi lại sau khi đăng nhập)");
        }, null);
    }

    /** [FR15] */
    public void doiMatKhau() {
        JPasswordField cu = new JPasswordField(24), moi = new JPasswordField(), nhapLai = new JPasswordField();
        Object[] o = {"Mật khẩu hiện tại:", cu, "Mật khẩu mới:", moi, "Xác nhận mật khẩu mới:", nhapLai};
        if (JOptionPane.showConfirmDialog(this, o, "Đổi mật khẩu", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE)
                != JOptionPane.OK_OPTION) return;
        String matKhauCu = new String(cu.getPassword()), matKhauMoi = new String(moi.getPassword());
        if (!matKhauMoi.equals(new String(nhapLai.getPassword()))) { thongBao("Lỗi: Mật khẩu xác nhận không khớp"); return; }
        if (!matKhauMoi.matches("\\S{4,}")) {
            thongBao("Lỗi: Mật khẩu mới phải ít nhất 4 ký tự và không có khoảng trắng");
            return;
        }
        chayNen("Đang đổi mật khẩu", () -> { Pop3Client.doiMatKhau(taiKhoan, matKhauCu, matKhauMoi); return null; }, ok -> {
            taiKhoan = new Account(taiKhoan.mayChu(), taiKhoan.ten(), matKhauMoi, taiKhoan.tls());
            thu.batDau(taiKhoan);
            chat.dieuKhien.doiTaiKhoan(taiKhoan);
            thongBao("Đổi mật khẩu thành công!");
        }, null);
    }
}
