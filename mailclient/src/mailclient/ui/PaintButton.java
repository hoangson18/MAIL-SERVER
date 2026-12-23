package mailclient.ui;

import java.awt.*;
import java.awt.event.*;
import javax.swing.JComponent;

/** Thanh phan tu ve va bam duoc. Lop con chi viet ham ve(); bien reChuot cho biet chuot co dang o tren khong. */
abstract class PaintButton extends JComponent {
    protected boolean reChuot;

    PaintButton(int rong, int cao, Runnable khiBam) {
        setPreferredSize(new Dimension(rong, cao));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setAlignmentX(LEFT_ALIGNMENT);
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { reChuot = true; repaint(); }
            @Override public void mouseExited(MouseEvent e) { reChuot = false; repaint(); }
            @Override public void mouseClicked(MouseEvent e) { if (isEnabled()) khiBam.run(); }
        });
    }

    protected abstract void ve(Graphics2D g, int w, int h);

    @Override protected final void paintComponent(Graphics g0) {
        Graphics2D g = Theme.muot(g0);
        ve(g, getWidth(), getHeight());
        g.dispose();
    }
}
