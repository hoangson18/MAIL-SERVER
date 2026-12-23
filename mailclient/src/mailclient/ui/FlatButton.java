package mailclient.ui;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JButton;

/** Nut phang kieu Gmail, gom hinh va / hoac chu. */
class FlatButton extends JButton {
    enum Kieu {
        XANH,       // nen xanh, chu trang: nut chinh
        NHAT,       // nen xanh nhat: Soan thu, Tao nhom
        CHU,        // chi co chu xanh
        VIEN,       // chu xanh co vien
        HINH,       // chi co hinh, nen tron hien ra khi re chuot
        TRANG       // chu trang, dat tren nen co mau
    }

    private final Kieu kieu;
    private final int coHinh;
    private Icons hinh;
    private Color mauHinh = Theme.CHU_PHU;

    FlatButton(String chu, Icons hinh, Kieu kieu, Runnable khiBam) { this(chu, hinh, kieu, 20, khiBam); }

    private FlatButton(String chu, Icons hinh, Kieu kieu, int coHinh, Runnable khiBam) {
        super(chu);
        this.hinh = hinh;
        this.kieu = kieu;
        this.coHinh = coHinh;
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFont(Theme.font(Font.BOLD, 14));
        addActionListener(e -> khiBam.run());
    }

    /** Nut chi co hinh; oVuong = canh cua nut, coHinh = canh cua hinh ben trong. */
    static FlatButton hinh(Icons hinh, String goiY, int oVuong, int coHinh, Runnable khiBam) {
        FlatButton b = new FlatButton("", hinh, Kieu.HINH, coHinh, khiBam);
        b.setToolTipText(goiY);
        b.setPreferredSize(new Dimension(oVuong, oVuong));
        return b;
    }

    static FlatButton hinh(Icons hinh, String goiY, Runnable khiBam) { return hinh(hinh, goiY, 40, 20, khiBam); }

    void doiHinh(Icons hinh, Color mau) {
        this.hinh = hinh;
        mauHinh = mau;
        repaint();
    }

    @Override public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) return super.getPreferredSize();
        int le = kieu == Kieu.CHU ? 12 : 24;
        return new Dimension(rongNoiDung() + le * 2, 40);
    }

    private int rongNoiDung() {
        int rongChu = getFontMetrics(getFont()).stringWidth(getText());
        return rongChu + (hinh == null ? 0 : coHinh) + (hinh == null || rongChu == 0 ? 0 : 8);
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = Theme.muot(g0);
        int w = getWidth(), h = getHeight();
        boolean bat = isEnabled(), re = bat && getModel().isRollover(), nhan = bat && getModel().isPressed();
        Color nen = switch (kieu) {
            case XANH -> !bat ? Theme.VIEN : nhan ? new Color(0x0842A0) : re ? new Color(0x0B4CBB) : Theme.XANH;
            case NHAT -> nhan ? new Color(0xA9D8F5) : re ? new Color(0xB4DEF8) : new Color(0xC2E7FF);
            case HINH, TRANG -> re ? Theme.RE_CHUOT : null;
            default -> re ? new Color(11, 87, 208, 24) : null;
        };
        Color muc = !bat ? (kieu == Kieu.HINH ? new Color(0xBDC1C6) : Theme.CHU_PHU) : switch (kieu) {
            case XANH, TRANG -> Color.WHITE;
            case NHAT -> Theme.XANH_DAM;
            case HINH -> mauHinh;
            default -> Theme.XANH;
        };
        int bo = kieu == Kieu.NHAT && h > 48 ? 18 : h;
        if (nen != null) {
            g.setColor(nen);
            g.fillRoundRect(0, 0, w, h, bo, bo);
        }
        if (kieu == Kieu.VIEN) {
            g.setColor(new Color(0x747775));
            g.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 1, h - 1, bo, bo));
        }
        int x = (w - rongNoiDung()) / 2;
        if (hinh != null) {
            hinh.ve(g, x, (h - coHinh) / 2.0, coHinh, muc);
            x += coHinh + 8;
        }
        g.setFont(getFont());
        g.setColor(muc);
        Theme.chu(g, getText(), x, h);
        g.dispose();
    }
}
