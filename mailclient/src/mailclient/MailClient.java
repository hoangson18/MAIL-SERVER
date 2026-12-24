package mailclient;

import javax.swing.*;

import mailclient.ui.DoDungChung.Theme;
import mailclient.ui.MainFrame;

/** Diem khoi dong client. */
public class MailClient {
    public static void main(String[] args) {
        // Linux trong VMware: card man hinh ao lam mat tung o 32 x 32 px khi Java ve qua XRender (nut, chu, hinh bi cat cut).
        // Tat XRender thi Java tu ve bang CPU. Phai dat truoc khi mo cua so dau tien; Windows bo qua dong nay.
        System.setProperty("sun.java2d.xrender", "false");
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception e) { /* giu giao dien mac dinh */ }
            Theme.install();
            new MainFrame().setVisible(true);
        });
    }
}
