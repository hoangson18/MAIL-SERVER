// GUI THU (man hinh soan thu). Giao thuc: SMTP, chay tren TCP cong 2525
// Bam nut Gui: ComposePopup.gui() -> MailController.gui() -> SmtpClient.guiThu() -> server SmtpSession
package mailclient.giaothuc.guithu_smtp;

import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.nio.file.Files;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;

import mailclient.Config;
import mailclient.DuLieu.*;
import mailclient.ui.DoDungChung.*;
import mailclient.ui.MainFrame;

/** [FR03][FR04] Cua so "Thu moi" noi o goc duoi ben phai: nguoi nhan, tieu de, noi dung, tep dinh kem, hang nut cong cu. */
public class ComposePopup extends JPanel {
    public enum Co { THUONG, THU_NHO, PHONG_TO }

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

    public ComposePopup(MainFrame khung) {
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

    public void mo(Draft d) {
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

    public void dong() { setVisible(false); }
    public Co co() { return co; }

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
    public void dangGui(boolean dang) {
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
