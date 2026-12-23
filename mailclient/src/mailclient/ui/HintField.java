package mailclient.ui;

import java.awt.*;
import javax.swing.JTextField;

/** O nhap co chu goi y mau xam khi dang trong. */
class HintField extends JTextField {
    private String goiY;

    HintField(String goiY) {
        this.goiY = goiY;
        setOpaque(false);
        setBorder(null);
        setForeground(Theme.CHU);
    }

    void setGoiY(String goiY) { this.goiY = goiY; repaint(); }

    @Override protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        if (!getText().isEmpty()) return;
        Graphics2D g = Theme.muot(g0);
        g.setColor(Theme.CHU_PHU);
        g.setFont(getFont());
        Theme.chu(g, goiY, getInsets().left, getHeight());
        g.dispose();
    }
}
