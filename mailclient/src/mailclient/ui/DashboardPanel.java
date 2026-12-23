package mailclient.ui;

import java.awt.*;
import java.util.*;
import javax.swing.*;

/** Khung sau dang nhap: thanh tren (menu, logo, tim kiem, tai khoan) + cot trai (Thu / Chat / Nhom) + noi dung. */
class DashboardPanel extends JPanel {
    enum Muc {
        THU("Thư", Icons.MAIL, "Tìm trong thư"),
        CHAT("Chat", Icons.CHAT, "Tìm người để trò chuyện"),
        NHOM("Nhóm", Icons.GROUP, "Tìm nhóm");

        final String ten, goiYTim;
        final Icons hinh;
        Muc(String ten, Icons hinh, String goiYTim) { this.ten = ten; this.hinh = hinh; this.goiYTim = goiYTim; }
    }

    private final MainFrame khung;
    private final CardLayout the = new CardLayout();
    private final JPanel noiDung = new JPanel(the);
    private final Map<Muc, NutMuc> nut = new EnumMap<>(Muc.class);
    private final HintField oTim = new HintField("");
    private final PaintButton nutTaiKhoan;
    private Muc dangMo = Muc.THU;
    private String ten = "?";

    DashboardPanel(MainFrame khung) {
        super(new BorderLayout());
        this.khung = khung;
        setBackground(Theme.NEN);

        // ---- thanh tren ----
        JComponent logo = Theme.hinh(145, 40, g -> {
            Theme.logo(g, 2, 8, 30);
            g.setFont(Theme.font(Font.PLAIN, 22));
            g.setColor(Theme.CHU_PHU);
            Theme.chu(g, "QSMAIL", 42, 40);
        });
        JPanel trai = Theme.hang(FlowLayout.LEFT, 4, FlatButton.hinh(Icons.MENU, "Thanh bên", this::anHienThanhBen), logo);
        trai.setPreferredSize(new Dimension(240, 48));
        oTim.setFont(Theme.font(Font.PLAIN, 16));
        JComponent kinhLup = Theme.hinh(56, 48, g -> Icons.SEARCH.ve(g, 16, 12, 24, Theme.CHU_PHU));
        RoundPanel hopTim = new RoundPanel(new Color(0xEAF1FB), null, 48,
                Theme.khung(Theme.le(0, 0, 0, 16), "West", kinhLup, "Center", oTim));
        hopTim.setMaximumSize(new Dimension(720, 48));                       // cua so hep thi tu co lai
        Box giuaTren = Box.createHorizontalBox();
        giuaTren.add(hopTim);
        nutTaiKhoan = new PaintButton(40, 40, this::menuTaiKhoan) {
            @Override protected void ve(Graphics2D g, int w, int h) { Theme.avatar(g, ten, 2, 2, 36, false); }
        };
        add(Theme.khung(Theme.le(8, 12, 8, 16), "West", trai, "Center", giuaTren,
                "East", Theme.giua(nutTaiKhoan)), "North");

        // ---- cot trai ----
        JPanel cot = Theme.cot(Theme.le(4, 0, 0, 0));
        for (Muc m : Muc.values()) {
            NutMuc b = new NutMuc(m);
            nut.put(m, b);
            cot.add(b);
        }
        add(cot, "West");

        noiDung.setOpaque(false);
        noiDung.add(khung.hopThu, "thu");
        noiDung.add(khung.chat, "chat");
        add(noiDung, "Center");

        Theme.khiGo(oTim, () -> {                                                    // [FR08]
            if (dangMo == Muc.THU) khung.hopThu.loc(oTim.getText()); else khung.chat.loc(oTim.getText());
        });
        mo(Muc.THU);
    }

    void mo(Muc muc) {
        oTim.setText("");                                   // bo loc cua muc dang mo truoc khi chuyen sang muc khac
        dangMo = muc;
        nut.values().forEach(Component::repaint);
        oTim.setGoiY(muc.goiYTim);
        khung.chat.hienThi(muc != Muc.THU, muc == Muc.NHOM);
        the.show(noiDung, muc == Muc.THU ? "thu" : "chat");
    }

    void datSo(Muc muc, int so) {
        nut.get(muc).so = so;
        nut.get(muc).repaint();
    }

    void datTen(String ten) {
        this.ten = ten;
        nutTaiKhoan.setToolTipText(ten);
        nutTaiKhoan.repaint();
    }

    private void anHienThanhBen() {
        if (dangMo == Muc.THU) khung.hopThu.anHienThanhBen(); else khung.chat.anHienThanhBen();
    }

    private void menuTaiKhoan() {
        new QuickMenu().tieuDe(khung.taiKhoan().ten() + " @ " + khung.taiKhoan().mayChu())
                .muc("Đổi mật khẩu", khung::doiMatKhau)
                .muc("Đăng xuất", khung::dangXuat)
                .hien(nutTaiKhoan, -160, nutTaiKhoan.getHeight() + 4);
    }

    /** Nut o cot trai: hinh trong vien thuoc, chu ben duoi, huy hieu so chua doc. */
    private final class NutMuc extends PaintButton {
        private final Muc muc;
        private final String chu;
        private int so;

        NutMuc(Muc muc) {
            super(72, 70, () -> mo(muc));
            this.muc = muc;
            chu = muc.ten;
        }

        @Override public Dimension getMaximumSize() { return getPreferredSize(); }

        @Override protected void ve(Graphics2D g, int w, int h) {
            boolean chon = dangMo == muc;
            if (chon || reChuot) {
                g.setColor(chon ? Theme.NEN_CHON : Theme.RE_CHUOT);
                g.fillRoundRect(8, 2, 56, 32, 32, 32);
            }
            muc.hinh.ve(g, 25, 7, 22, chon ? Theme.XANH_DAM : Theme.CHU_PHU);
            g.setFont(Theme.font(chon ? Font.BOLD : Font.PLAIN, 12));
            g.setColor(chon ? Theme.CHU : Theme.CHU_PHU);
            Theme.chu(g, chu, (w - g.getFontMetrics().stringWidth(chu)) / 2, 90);
            Theme.huyHieu(g, so, 64, 9, Theme.DO);
        }
    }
}
