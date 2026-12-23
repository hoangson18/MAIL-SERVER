package mailclient.ui;

import java.awt.*;

/** 1 dong trong thanh ben: thu muc thu (hinh + ten + so) hoac nguoi / nhom chat (avatar + ten + dong phu + so chua doc). */
class NavItem extends PaintButton {
    private final Icons hinh;                 // null = dang nguoi / nhom
    private final String ten, dongPhu;
    private final Boolean online;             // null = khong phai 1 nguoi (nhom): avatar vuong, khong co cham trang thai
    private int so;
    private boolean inDam, dangChon;

    /** Thu muc thu. */
    NavItem(Icons hinh, String ten, Runnable khiBam) {
        super(10, 34, khiBam);
        this.hinh = hinh;
        this.ten = ten;
        dongPhu = "";
        online = null;
    }

    /** Nguoi hoac nhom chat. */
    NavItem(String ten, String dongPhu, Boolean online, Runnable khiBam) {
        super(10, 56, khiBam);
        hinh = null;
        this.ten = ten;
        this.dongPhu = dongPhu;
        this.online = online;
    }

    @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }

    /** inDam: co so thi ten in dam (thu / tin chua doc). */
    void datSo(int so, boolean inDam) {
        this.so = so;
        this.inDam = inDam && so > 0;
        repaint();
    }

    void chon(boolean dangChon) { this.dangChon = dangChon; repaint(); }

    @Override protected void ve(Graphics2D g, int w, int h) {
        if (dangChon || reChuot) {
            int bo = hinh != null ? h : 20;
            g.setColor(dangChon ? Theme.NEN_CHON : Theme.RE_CHUOT);
            g.fillRoundRect(0, 0, w, h, bo, bo);
        }
        if (hinh != null) veThuMuc(g, w, h); else veNguoi(g, w, h);
    }

    private void veThuMuc(Graphics2D g, int w, int h) {
        Color muc = dangChon ? Theme.XANH_DAM : Theme.CHU;
        hinh.ve(g, 16, (h - 20) / 2.0, 20, muc);
        g.setColor(muc);
        g.setFont(Theme.font(dangChon || inDam ? Font.BOLD : Font.PLAIN, 14));
        Theme.chu(g, Theme.vua(ten, g.getFontMetrics(), w - 96), 52, h);
        if (so == 0) return;
        String s = so > 99 ? "99+" : String.valueOf(so);
        g.setFont(Theme.font(Font.BOLD, 12));
        Theme.chu(g, s, w - 16 - g.getFontMetrics().stringWidth(s), h);
    }

    private void veNguoi(Graphics2D g, int w, int h) {
        Theme.avatar(g, ten, 12, 9, 38, online == null);
        if (online != null) {
            g.setColor(Color.WHITE);
            g.fillOval(37, 34, 13, 13);
            g.setColor(online ? Theme.XANH_LA : Theme.XAM);
            g.fillOval(39, 36, 9, 9);
        }
        int rong = w - 74 - (so > 0 ? 30 : 0);
        g.setFont(Theme.font(inDam ? Font.BOLD : Font.PLAIN, 14));
        g.setColor(Theme.CHU);
        Theme.chu(g, Theme.vua(ten, g.getFontMetrics(), rong), 62, h - 18);
        g.setFont(Theme.font(Font.PLAIN, 12));
        g.setColor(Theme.CHU_PHU);
        Theme.chu(g, Theme.vua(dongPhu, g.getFontMetrics(), rong), 62, h + 18);
        Theme.huyHieu(g, so, w - 12, h / 2, Theme.XANH);
    }
}
