package mailclient.ui;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import javax.swing.border.Border;

/** Trang cuon doc: luon rong bang khung nhin (de chu tu xuong dong), cac thanh phan xep tu tren xuong. */
class Page extends JPanel implements Scrollable {
    private int rongCu = -1;

    Page(Border vien) {
        setOpaque(false);
        setBorder(vien);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        addComponentListener(new ComponentAdapter() {        // doi be rong thi so dong chu doi theo, phai xep lai
            @Override public void componentResized(ComponentEvent e) {
                if (getWidth() == rongCu) return;
                rongCu = getWidth();
                SwingUtilities.invokeLater(Page.this::revalidate);
            }
        });
    }

    @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
    @Override public int getScrollableUnitIncrement(Rectangle r, int huong, int chieu) { return 18; }
    @Override public int getScrollableBlockIncrement(Rectangle r, int huong, int chieu) { return Math.max(40, r.height - 40); }
    @Override public boolean getScrollableTracksViewportWidth() { return true; }
    @Override public boolean getScrollableTracksViewportHeight() { return false; }
}
