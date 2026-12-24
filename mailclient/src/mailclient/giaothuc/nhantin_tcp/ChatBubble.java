// NHAN TIN: ve 1 tin nhan (bong bong chu, tep, anh)
package mailclient.giaothuc.nhantin_tcp;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;
import java.util.stream.*;
import javax.imageio.ImageIO;
import javax.swing.*;

import mailclient.DuLieu.*;
import mailclient.ui.DoDungChung.*;

/** Dung thanh phan hien 1 tin nhan: dong su kien o giua, hoac "ten + gio" va bong bong chu / tep / anh (kieu Messenger). */
public final class ChatBubble {
    private ChatBubble() {}

    private static final Color NEN_TOI = new Color(0x0084FF), NEN_HO = new Color(0xE4E6EB);
    private static final int RONG_CHU = 420, CANH_ANH = 260;

    /** truoc = tin ngay phia tren (null neu la tin dau): cung nguoi va cach nhau duoi 5 phut thi khong lap lai ten, gio. */
    static JComponent tao(ChatMessage t, ChatMessage truoc, String toi, Consumer<ChatMessage> luuTep) {
        if (t.laSuKien()) {
            JPanel p = Theme.hang(FlowLayout.CENTER, 0, Theme.nhan(suKien(t, toi), Font.PLAIN, 12, Theme.CHU_PHU));
            p.setBorder(Theme.le(4, 0, 4, 0));
            return p;
        }
        boolean cuaToi = t.tu().equals(toi);
        boolean lien = truoc != null && !truoc.laSuKien() && truoc.tu().equals(t.tu()) && t.luc() - truoc.luc() < 5 * 60_000;
        int canLe = cuaToi ? FlowLayout.RIGHT : FlowLayout.LEFT;
        Color mauChu = cuaToi ? Color.WHITE : new Color(0x050505);

        JComponent ruot = t.laTep() ? tep(t, mauChu, luuTep) : chu(Theme.thayEmoji(t.noiDung()), mauChu);
        RoundPanel bong = new RoundPanel(cuaToi ? NEN_TOI : NEN_HO, null, 18, ruot);
        bong.setBorder(Theme.le(8, 14, 8, 14));

        JPanel cot = Theme.cot(Theme.le(0, 0, lien ? 3 : 6, 0));
        if (!lien) {
            JLabel ten = Theme.nhan(cuaToi ? "Bạn" : t.tu(), Font.BOLD, 12, cuaToi ? NEN_TOI : Theme.mauCua(t.tu()));
            JLabel gio = Theme.nhan(gio(t.luc()), Font.PLAIN, 11, Theme.CHU_PHU);
            cot.add(cuaToi ? Theme.hang(canLe, 6, gio, ten) : Theme.hang(canLe, 6, ten, gio));
            cot.add(Theme.cach(2));
        }
        cot.add(Theme.hang(canLe, 0, bong));
        return cot;
    }

    private static String gio(long luc) {
        LocalDateTime t = LocalDateTime.ofInstant(Instant.ofEpochMilli(luc), ZoneId.systemDefault());
        return t.format(DateTimeFormatter.ofPattern(t.toLocalDate().equals(LocalDate.now()) ? "HH:mm" : "HH:mm dd/MM"));
    }

    private static String suKien(ChatMessage t, String toi) {
        String ai = t.tu().equals(toi) ? "Bạn" : t.tu();
        return switch (t.loai()) {
            case "NEW" -> ai + " đã tạo nhóm";
            case "LEAVE" -> ai + " đã rời khỏi nhóm";
            case "ADD" -> ai + " đã thêm " + Stream.of(t.noiDung().split(",")).map(s -> s.equals(toi) ? "bạn" : s)
                    .collect(Collectors.joining(", ")) + " vào nhóm";
            default -> t.noiDung();
        };
    }

    /** Bong bong om sat chu, rong toi da RONG_CHU roi xuong dong. */
    private static JComponent chu(String noiDung, Color mau) {
        JTextArea o = Theme.vanBan(noiDung, 14, mau);
        FontMetrics fm = o.getFontMetrics(o.getFont());
        int rong = Math.min(RONG_CHU, noiDung.lines().mapToInt(fm::stringWidth).max().orElse(12) + 4);
        o.setSize(rong, Short.MAX_VALUE);                                // dat be rong truoc de tinh duoc so dong
        o.setPreferredSize(new Dimension(rong, o.getPreferredSize().height));
        return o;
    }

    /** [FR12] Tep gui qua chat: ten + nut tai; tep anh thi hien luon anh thu nho. */
    private static JComponent tep(ChatMessage t, Color mau, Consumer<ChatMessage> luuTep) {
        FlatButton.Kieu kieu = mau == Color.WHITE ? FlatButton.Kieu.TRANG : FlatButton.Kieu.CHU;
        FlatButton nutTai = new FlatButton("Tải về", null, kieu, () -> luuTep.accept(t));
        nutTai.setPreferredSize(new Dimension(72, 26));
        JLabel ten = Theme.nhan(t.tenTep(), Font.BOLD, 13, mau);
        JPanel hang = Theme.hang(FlowLayout.LEFT, 6, Theme.hinh(18, 26, g -> Icons.ATTACH.ve(g, 0, 4, 18, mau)), ten, nutTai);
        Image anh = anhNho(t);
        return anh == null ? hang : Theme.cot(null, new JLabel(new ImageIcon(anh)), Theme.cach(6), hang);
    }

    private static Image anhNho(ChatMessage t) {
        if (!t.tenTep().toLowerCase().matches(".*\\.(png|jpe?g|gif|bmp)")) return null;
        try {
            BufferedImage anh = ImageIO.read(new ByteArrayInputStream(t.duLieuTep()));
            if (anh == null) return null;
            double tiLe = Math.min(1, (double) CANH_ANH / Math.max(anh.getWidth(), anh.getHeight()));
            int w = Math.max(1, (int) (anh.getWidth() * tiLe)), h = Math.max(1, (int) (anh.getHeight() * tiLe));
            return anh.getScaledInstance(w, h, Image.SCALE_SMOOTH);
        } catch (IOException | IllegalArgumentException e) {
            return null;                                                 // tep hong thi chi hien ten
        }
    }
}
