package mailclient;

import javax.swing.*;

import mailclient.ui.MainFrame;
import mailclient.ui.Theme;

/** Diem khoi dong client. */
public class MailClient {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception e) { /* giu giao dien mac dinh */ }
            Theme.install();
            new MainFrame().setVisible(true);
        });
    }
}
