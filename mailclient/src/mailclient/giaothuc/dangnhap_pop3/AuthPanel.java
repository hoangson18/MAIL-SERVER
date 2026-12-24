// DANG NHAP, DANG KY, QUEN MAT KHAU. Giao thuc: POP3, chay tren TCP cong 1100
// Bam nut Dang nhap: AuthPanel.gui() -> MainFrame.dangNhap() -> Pop3Client (USER, PASS) -> server Pop3Session -> UserStore
package mailclient.giaothuc.dangnhap_pop3;

import java.awt.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import javax.swing.*;

import mailclient.Config;
import mailclient.DuLieu.*;
import mailclient.giaothuc.khacmang_internet.Internet;
import mailclient.giaothuc.timmaychu_udp.ServerFinder;
import mailclient.ui.DoDungChung.*;
import mailclient.ui.MainFrame;

/** [FR01][FR02][FR14] Man hinh dang nhap / tao tai khoan. */
public class AuthPanel extends JPanel {
    private static final Path TEP_NHO = Config.THU_MUC.resolve("dangnhap.properties");

    private final MainFrame khung;
    private final JTextField mayChu = Theme.vienNhap(new JTextField()), ten = Theme.vienNhap(new JTextField());
    private final JPasswordField matKhau = Theme.vienNhap(new JPasswordField());
    private final JCheckBox tls = new JCheckBox("Mã hóa kết nối (TLS)");
    private final JLabel tieuDe = Theme.nhan("", Font.PLAIN, 26, Theme.CHU), moTa = Theme.nhan("", Font.PLAIN, 15, Theme.CHU);
    private final JTextArea thongBao = Theme.vanBan(" ", 13, Theme.CHU_PHU);
    private final FlatButton nutChinh = new FlatButton("", null, FlatButton.Kieu.XANH, this::gui);
    private final FlatButton nutDoi = new FlatButton("", null, FlatButton.Kieu.CHU, () -> doiCheDo(!dangNhap()));
    private final FlatButton nutQuen = new FlatButton("Quên mật khẩu?", null, FlatButton.Kieu.CHU, this::quenMatKhau);
    private final FlatButton nutTim = new FlatButton("Tìm máy chủ", Icons.SEARCH, FlatButton.Kieu.CHU, this::timMayChu);

    public AuthPanel(MainFrame khung) {
        super(new GridBagLayout());
        this.khung = khung;
        setBackground(Theme.NEN);
        tls.setOpaque(false);
        tls.setFont(Theme.font(Font.PLAIN, 13));
        tls.setToolTipText("Dùng khi nhập IP. Nhập tên miền thì lúc nào cũng được mã hóa.");
        nutTim.setFont(Theme.font(Font.BOLD, 12));
        nutTim.setPreferredSize(new Dimension(130, 24));
        nutQuen.setPreferredSize(new Dimension(140, 30));

        JPanel cot = Theme.cot(Theme.le(36, 40, 30, 40),
                Theme.hang(FlowLayout.CENTER, 0, Theme.hinh(44, 46, g -> Theme.logo(g, 0, 0, 44))),
                Theme.hang(FlowLayout.CENTER, 0, tieuDe), Theme.cach(4), Theme.hang(FlowLayout.CENTER, 0, moTa), Theme.cach(22),
                Theme.khung(null, "West", nhanO("Địa chỉ máy chủ (IP hoặc tên miền)"), "East", nutTim), mayChu, Theme.cach(12),
                nhanO("Tên người dùng"), ten, Theme.cach(12),
                nhanO("Mật khẩu"), matKhau, Theme.cach(4),
                Theme.khung(null, "West", tls, "East", nutQuen),
                Theme.khung(Theme.le(8, 2, 0, 0), "Center", thongBao),
                Box.createVerticalGlue(),
                Theme.khung(null, "West", nutDoi, "East", nutChinh));
        RoundPanel the = new RoundPanel(Color.WHITE, Theme.VIEN, 28, cot);
        the.setPreferredSize(new Dimension(440, 560));
        add(the);

        matKhau.addActionListener(e -> gui());
        docDaNho();
        doiCheDo(true);
    }

    private static JLabel nhanO(String chu) {
        JLabel l = Theme.nhan(chu, Font.PLAIN, 12, Theme.CHU_PHU);
        l.setBorder(Theme.le(0, 0, 4, 0));
        return l;
    }

    // ============================== hanh dong ==============================

    private boolean dangNhap() { return nutChinh.getText().equals("Đăng nhập"); }

    private void doiCheDo(boolean dangNhap) {
        tieuDe.setText(dangNhap ? "Đăng nhập" : "Tạo tài khoản");
        moTa.setText(dangNhap ? "Đăng nhập tài khoản Mail của bạn" : "Chọn tên người dùng và mật khẩu");
        nutChinh.setText(dangNhap ? "Đăng nhập" : "Đăng ký");
        nutDoi.setText(dangNhap ? "Tạo tài khoản" : "Đăng nhập thay thế");
        nutQuen.setVisible(dangNhap);
        thongTin(" ");
    }

    /** Server luu ten chu thuong nen doi luon o day, de sau nay so sanh "co phai minh khong" cho dung. */
    private Account docO() {
        String diaChi = mayChu.getText().trim().replaceFirst("^https?://", "").replaceFirst("/.*", "");
        return new Account(diaChi, ten.getText().trim().toLowerCase(Locale.ROOT).replaceFirst("@.*", ""),
                new String(matKhau.getPassword()).trim(), tls.isSelected() && !Internet.la(diaChi));
    }

    private void gui() {
        Account tk = docO();
        if (tk.mayChu().isEmpty() || tk.ten().isEmpty() || tk.matKhau().isEmpty())
            baoLoi("Hãy nhập đủ địa chỉ máy chủ, tên người dùng và mật khẩu");
        else if (dangNhap()) khung.dangNhap(tk);
        else khung.dangKy(tk);
    }

    private void quenMatKhau() {
        Account tk = docO();
        if (tk.mayChu().isEmpty() || tk.ten().isEmpty()) baoLoi("Hãy nhập địa chỉ máy chủ và tên người dùng");
        else khung.quenMatKhau(tk);
    }

    /** [FR17] Do server trong mang LAN bang UDP broadcast: 1 server thi dien luon, nhieu server thi cho chon. */
    private void timMayChu() {
        khung.chayNen("Đang tìm máy chủ trong mạng LAN", ServerFinder::tim, ds -> {
            if (ds.isEmpty()) { baoLoi("Không thấy máy chủ nào, hãy hỏi IP hoặc tên miền của máy chạy server"); return; }
            thongTin("Tìm thấy " + ds.size() + " máy chủ: " + String.join(", ", ds.keySet()));
            if (ds.size() == 1) { mayChu.setText(ds.values().iterator().next()); return; }
            QuickMenu menu = new QuickMenu();
            ds.forEach((tenMay, ip) -> menu.muc(tenMay + "  (" + ip + ")", () -> mayChu.setText(ip)));
            menu.hien(mayChu, 0, mayChu.getHeight());
        }, null);
    }

    // ============================== MainFrame goi ==============================

    public void dien(String tenMoi, String matKhauMoi) {
        doiCheDo(true);
        ten.setText(tenMoi);
        matKhau.setText(matKhauMoi);
        matKhau.requestFocusInWindow();
    }

    public void baoLoi(String chu)   { ghi(chu, Theme.DO, true); }
    public void thongTin(String chu) { ghi(chu, Theme.XANH_LA, true); }
    public void dangXuLy(String chu) { ghi(chu, Theme.CHU_PHU, false); }      // khoa nut trong luc cho server

    private void ghi(String chu, Color mau, boolean moNut) {
        thongBao.setForeground(mau);
        thongBao.setText(chu);
        nutChinh.setEnabled(moNut);
        nutTim.setEnabled(moNut);
    }

    // ============================== [FR24] nho may chu, ten dang nhap (khong nho mat khau) ==============================

    private void docDaNho() {
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(TEP_NHO)) { p.load(r); } catch (IOException e) { /* lan dau chay */ }
        mayChu.setText(Config.MAY_CHU_DIEN_SAN != null ? Config.MAY_CHU_DIEN_SAN : p.getProperty("maychu", "127.0.0.1"));
        ten.setText(p.getProperty("ten", ""));
        tls.setSelected(Boolean.parseBoolean(p.getProperty("tls")));
        if (Config.TEST != null) {                                        // server test luon co an, binh, cuong / 1234
            ten.setText(Config.TEST);
            matKhau.setText("1234");
        }
    }

    public void nho(Account tk) {
        Properties p = new Properties();
        p.setProperty("maychu", tk.mayChu());
        p.setProperty("ten", tk.ten());
        p.setProperty("tls", String.valueOf(tls.isSelected()));
        try {
            Files.createDirectories(Config.THU_MUC);
            try (Writer w = Files.newBufferedWriter(TEP_NHO)) { p.store(w, "QSMAIL"); }
        } catch (IOException e) { /* khong ghi duoc thi lan sau go lai */ }
    }
}
