package mailclient.ui;

import java.awt.*;
import javax.swing.*;

import mailclient.net.VoiceClient;

/** [FR18] Cua so goi thoai. Trang thai: dang goi di / co nguoi goi den -> dang noi chuyen (dong ho chay). */
class CallDialog extends JDialog {
    private final JLabel trangThai = Theme.nhan("", Font.PLAIN, 14, Theme.CHU_PHU);
    private final FlatButton nutNghe = new FlatButton("Nghe máy", Icons.PHONE, FlatButton.Kieu.XANH, this::nghe);
    private final FlatButton nutMic = new FlatButton("Tắt mic", null, FlatButton.Kieu.NHAT, this::doiMic);
    private final FlatButton nutTat;
    private final Timer dongHo = new Timer(1000, e -> dem());
    private final Runnable khiNghe;
    private VoiceClient am;                                    // null = chua noi may
    private int giay;

    CallDialog(JFrame cha, String benKia, boolean goiDen, Runnable khiNghe, Runnable khiTat) {
        super(cha, "Gọi thoại", false);
        this.khiNghe = khiNghe;
        trangThai.setText(goiDen ? "đang gọi cho bạn" : "Đang gọi…");
        nutNghe.setVisible(goiDen);
        nutMic.setVisible(false);
        nutTat = new FlatButton(goiDen ? "Từ chối" : "Kết thúc", null, FlatButton.Kieu.VIEN, khiTat);
        JPanel goc = Theme.cot(Theme.le(24, 32, 24, 32),
                Theme.hang(FlowLayout.CENTER, 0, Theme.hinh(72, 72, g -> Theme.avatar(g, benKia, 0, 0, 72, false))), Theme.cach(12),
                Theme.hang(FlowLayout.CENTER, 0, Theme.nhan(benKia, Font.BOLD, 18, Theme.CHU)), Theme.cach(4),
                Theme.hang(FlowLayout.CENTER, 0, trangThai), Theme.cach(20),
                Theme.hang(FlowLayout.CENTER, 8, nutNghe, nutMic, nutTat));
        goc.setOpaque(true);
        setContentPane(goc);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent e) { khiTat.run(); }
        });
        pack();
        setSize(Math.max(340, getWidth()), getHeight());
        setResizable(false);
        setLocationRelativeTo(cha);
        if (goiDen) getToolkit().beep();
    }

    private void nghe() {
        nutNghe.setEnabled(false);
        khiNghe.run();
    }

    /** Hai ben da noi may: am thanh bat dau chay, dong ho bat dau dem. */
    void noiMay(VoiceClient am) {
        this.am = am;
        nutTat.setText("Kết thúc");
        nutNghe.setVisible(false);
        nutMic.setVisible(true);
        trangThai.setText("00:00");
        dongHo.start();
    }

    private void dem() {
        giay++;
        trangThai.setText(String.format("%02d:%02d", giay / 60, giay % 60));
    }

    private void doiMic() {
        boolean tat = nutMic.getText().equals("Tắt mic");
        am.tatMic(tat);
        nutMic.setText(tat ? "Bật mic" : "Tắt mic");
    }

    @Override public void dispose() {
        dongHo.stop();
        if (am != null) am.close();
        super.dispose();
    }
}
