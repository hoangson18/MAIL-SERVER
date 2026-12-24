// GOI THOAI, GOI VIDEO (cua so cuoc goi). Tieng va hinh: UDP cong 5001. Do chuong, nghe, cup may: TCP cong 5000 (kenh chat)
// Bam nut goi: ChatController.goi() -> CALL -> CallDialog -> VoiceClient gui tieng, hinh -> server UdpServer -> CallHub
package mailclient.giaothuc.goi_udp;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.Timer;

import mailclient.ui.DoDungChung.*;

/** [FR18] Cua so goi nhom: moi nguoi 1 o (hinh camera hoac avatar). Goi thoai chi khac goi video o cho chua bat camera. */
public class CallDialog extends JDialog {
    private static final int RONG = 240, CAO = 180;            // 1 o, cung ti le voi anh 320 x 240

    /** Anh moi nhat cua 1 nguoi va luc nhan duoc: qua 2 giay khong co anh moi (tat camera) thi hien lai avatar. */
    private record Khung(BufferedImage anh, long luc) {}

    private final JLabel trangThai = Theme.nhan("", Font.PLAIN, 14, Theme.CHU_PHU);
    private final JPanel luoi = new JPanel(new GridLayout(0, 1, 8, 8));
    private final FlatButton nutNghe = new FlatButton("Nghe máy", Icons.PHONE, FlatButton.Kieu.XANH, this::nghe);
    private final FlatButton nutMic = new FlatButton("Tắt mic", null, FlatButton.Kieu.NHAT, this::doiMic);
    private final FlatButton nutCamera = new FlatButton("Bật camera", Icons.VIDEO, FlatButton.Kieu.NHAT, this::doiCamera);
    private final FlatButton nutTat;
    private final Timer dongHo = new Timer(1000, e -> dem());
    private final Runnable khiNghe;
    private final boolean video;
    private final Map<String, Khung> hinh = new HashMap<>();
    private String minh;
    private VoiceClient duongTruyen;                           // null = chua noi may
    private Camera camera;                                     // null = dang tat
    private int soNguoi, giay;

    /** nguoiGoi = null: chinh minh goi di. */
    public CallDialog(JFrame cha, String nhom, String nguoiGoi, boolean video, Runnable khiNghe, Runnable khiTat) {
        super(cha, (video ? "Gọi video - " : "Gọi thoại - ") + nhom, false);
        this.khiNghe = khiNghe;
        this.video = video;
        boolean goiDen = nguoiGoi != null;
        trangThai.setText(goiDen ? nguoiGoi + (video ? " đang gọi video cho nhóm" : " đang gọi cho nhóm") : "Đang gọi…");
        nutNghe.setVisible(goiDen);
        nutMic.setVisible(false);
        nutCamera.setVisible(false);
        nutTat = new FlatButton(goiDen ? "Từ chối" : "Kết thúc", null, FlatButton.Kieu.VIEN, khiTat);
        luoi.setOpaque(false);
        luoi.add(Theme.hinh(RONG, 72, g -> Theme.avatar(g, nhom, (RONG - 72) / 2, 0, 72, true)));
        JPanel goc = Theme.cot(Theme.le(24, 32, 24, 32),
                Theme.hang(FlowLayout.CENTER, 0, luoi), Theme.cach(12),
                Theme.hang(FlowLayout.CENTER, 0, Theme.nhan(nhom, Font.BOLD, 18, Theme.CHU)), Theme.cach(4),
                Theme.hang(FlowLayout.CENTER, 0, trangThai), Theme.cach(20),
                Theme.hang(FlowLayout.CENTER, 8, nutNghe, nutMic, nutCamera, nutTat));
        goc.setOpaque(true);
        setContentPane(goc);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent e) { khiTat.run(); }
        });
        setResizable(false);
        pack();
        setLocationRelativeTo(cha);
        if (goiDen) getToolkit().beep();
    }

    private void nghe() {
        nutNghe.setEnabled(false);
        khiNghe.run();
    }

    /** Da vao cuoc goi: tieng bat dau chay, goi video thi bat luon camera. */
    public void noiMay(String minh, VoiceClient duongTruyen) {
        this.minh = minh;
        this.duongTruyen = duongTruyen;
        nutTat.setText("Kết thúc");
        nutNghe.setVisible(false);
        nutMic.setVisible(true);
        nutCamera.setVisible(true);
        dongHo.start();
        if (video) doiCamera();
    }

    /** Server bao ai dang trong cuoc goi: xep lai cac o, vd 4 nguoi thi 2 x 2. */
    public void datNguoi(List<String> ds) {
        soNguoi = ds.size();
        luoi.removeAll();
        ((GridLayout) luoi.getLayout()).setColumns((int) Math.ceil(Math.sqrt(soNguoi)));
        for (String ten : ds) luoi.add(Theme.hinh(RONG, CAO, g -> veNguoi(g, ten)));
        pack();
        setLocationRelativeTo(getOwner());
    }

    public void datHinh(String ten, BufferedImage anh) {
        hinh.put(ten, new Khung(anh, System.currentTimeMillis()));
        luoi.repaint();
    }

    private void veNguoi(Graphics2D g, String ten) {
        g.setColor(Theme.CHU);
        g.fillRoundRect(0, 0, RONG, CAO, 16, 16);
        Khung k = hinh.get(ten);
        if (k != null && System.currentTimeMillis() - k.luc < 2000) g.drawImage(k.anh, 0, 0, RONG, CAO, null);
        else Theme.avatar(g, ten, (RONG - 72) / 2, (CAO - 72) / 2, 72, false);
        g.setFont(Theme.font(Font.BOLD, 13));
        g.setColor(Color.WHITE);
        g.drawString(ten.equals(minh) ? "Bạn" : ten, 12, CAO - 12);
    }

    /** Moi giay: tang dong ho khi da co nguoi nghe, ve lai de o nao het hinh thi hien avatar. */
    private void dem() {
        if (soNguoi > 1) giay++;
        trangThai.setText(giay == 0 ? "Đang gọi…" : String.format("%02d:%02d", giay / 60, giay % 60));
        luoi.repaint();
    }

    private void doiMic() {
        boolean tat = nutMic.getText().equals("Tắt mic");
        duongTruyen.tatMic(tat);
        nutMic.setText(tat ? "Bật mic" : "Tắt mic");
    }

    private void doiCamera() {
        if (camera == null) {
            camera = new Camera(jpeg -> {
                duongTruyen.guiHinh(jpeg);
                BufferedImage anh = VoiceClient.giaiMa(jpeg);
                if (anh != null) SwingUtilities.invokeLater(() -> { if (camera != null) datHinh(minh, anh); });
            }, loi -> SwingUtilities.invokeLater(() -> {
                if (camera == null) return;
                doiCamera();
                JOptionPane.showMessageDialog(this, loi, "Camera", JOptionPane.WARNING_MESSAGE);
            }));
        } else {
            camera.close();
            camera = null;
            hinh.remove(minh);
            luoi.repaint();
        }
        nutCamera.setText(camera == null ? "Bật camera" : "Tắt camera");
    }

    @Override public void dispose() {
        dongHo.stop();
        if (camera != null) camera.close();
        camera = null;
        if (duongTruyen != null) duongTruyen.close();
        super.dispose();
    }
}
