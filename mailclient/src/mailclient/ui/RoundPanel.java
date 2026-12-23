package mailclient.ui;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import javax.swing.*;

/** Panel nen bo goc; thanh phan ben trong cung bi cat theo goc bo. */
class RoundPanel extends JPanel {
    private final Color nen, vien;             // vien = null: khong ve vien
    private final int bo;

    RoundPanel(Color nen, Color vien, int bo, Component con) {
        super(new BorderLayout());
        this.nen = nen;
        this.vien = vien;
        this.bo = bo;
        setOpaque(false);
        add(con);
    }

    private Shape hinhDang() { return new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), bo, bo); }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = Theme.muot(g0);
        g.setColor(nen);
        g.fill(hinhDang());
        if (vien != null) {
            g.setColor(vien);
            g.draw(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1, getHeight() - 1, bo, bo));
        }
        g.dispose();
    }

    @Override protected void paintChildren(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.clip(hinhDang());
        super.paintChildren(g);
        g.dispose();
    }
}
