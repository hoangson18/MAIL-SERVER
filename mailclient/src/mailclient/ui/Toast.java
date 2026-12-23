package mailclient.ui;

import java.awt.*;
import javax.swing.Timer;

/** Thong bao noi o goc duoi ben trai, co the kem 1 nut ("Mở", "Hoàn tác"). Tu tat sau vai giay. */
class Toast extends PaintButton {
    private static final int RONG_TOI_DA = 520;
    private String chu = "", chuNut = "";
    private Runnable khiBam;
    private final Timer henTat = new Timer(4000, e -> setVisible(false));

    Toast() {
        super(0, 48, () -> { });
        henTat.setRepeats(false);
        setVisible(false);
        addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                setVisible(false);
                if (khiBam != null) khiBam.run();
            }
        });
    }

    /** chuNut = null neu khong can nut. */
    void hien(String chu, String chuNut, Runnable khiBam) {
        this.chuNut = chuNut == null ? "" : chuNut;
        this.khiBam = khiBam;
        FontMetrics fm = getFontMetrics(Theme.font(Font.PLAIN, 14)), fmNut = getFontMetrics(Theme.font(Font.BOLD, 14));
        this.chu = Theme.vua(chu, fm, RONG_TOI_DA);
        int rongNut = chuNut == null ? 0 : fmNut.stringWidth(chuNut) + 24;
        setSize(Math.max(180, fm.stringWidth(this.chu) + 48 + rongNut), 48);
        setVisible(true);
        repaint();
        henTat.setInitialDelay(khiBam == null ? 4000 : 7000);
        henTat.restart();
    }

    @Override protected void ve(Graphics2D g, int w, int h) {
        g.setColor(new Color(0x2B2D30));
        g.fillRoundRect(0, 0, w, h, 10, 10);
        g.setFont(Theme.font(Font.PLAIN, 14));
        g.setColor(Color.WHITE);
        Theme.chu(g, chu, 24, h);
        g.setFont(Theme.font(Font.BOLD, 14));
        g.setColor(new Color(0xA8C7FA));
        Theme.chu(g, chuNut, w - 24 - g.getFontMetrics().stringWidth(chuNut), h);
    }
}
