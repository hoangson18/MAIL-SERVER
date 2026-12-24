// DOC THU (man hinh doc 1 thu). Thu da tai ve bang POP3 (Pop3Client), tep dinh kem tai khi bam vao (lenh ATTACH)
package mailclient.giaothuc.nhanthu_pop3;

import java.awt.*;
import javax.swing.*;

import mailclient.DuLieu.*;
import mailclient.ui.DoDungChung.*;
import mailclient.ui.MainFrame;

/** [FR07] Man hinh doc 1 thu: thanh nut, tieu de, nguoi gui, noi dung, tep dinh kem, cac nut tra loi. */
public class MailReader extends JPanel {
    private MainFrame khung;
    private MailPanel cha;
    private Mail thu;                                        // thu dang doc

    private final JTextArea tieuDe = Theme.vanBan("", 22, Theme.CHU), noiDung = Theme.vanBan("", 14, Theme.CHU);
    private final JLabel thuMuc = Theme.nhan("", Font.PLAIN, 12, Theme.CHU_PHU);
    private final JLabel ten = Theme.nhan("", Font.BOLD, 14, Theme.CHU), diaChi = Theme.nhan("", Font.PLAIN, 12, Theme.CHU_PHU);
    private final JLabel den = Theme.nhan("", Font.PLAIN, 12, Theme.CHU_PHU), ngay = Theme.nhan("", Font.PLAIN, 12, Theme.CHU_PHU);
    private final JPanel tep = Theme.cot(Theme.le(20, 52, 0, 0));
    private final FlatButton nutXoa = FlatButton.hinh(Icons.TRASH, "", () -> cha.xoa(thu));
    private final FlatButton nutSao = FlatButton.hinh(Icons.STAR, "Gắn / bỏ dấu sao", () -> khung.thu.ganSao(thu));
    private final FlatButton nutTamAn = FlatButton.hinh(Icons.CLOCK, "Tạm ẩn", this::tamAn);
    private final FlatButton nutChuaDoc = FlatButton.hinh(Icons.MAIL, "Đánh dấu chưa đọc", () -> cha.danhDau(thu, false));
    private final FlatButton nutKhoiPhuc = new FlatButton("Khôi phục", null, FlatButton.Kieu.CHU, () -> khung.thu.khoiPhuc(thu));
    private final FlatButton nutHuyHen = new FlatButton("Hủy hẹn giờ gửi", null, FlatButton.Kieu.CHU, () -> khung.thu.huyHen(thu));
    private final FlatButton nutTatCa = new FlatButton("Trả lời tất cả", Icons.REPLY_ALL, FlatButton.Kieu.VIEN,
            () -> khung.thu.traLoi(thu, true));

    MailReader(MainFrame khung, MailPanel cha) {
        super(new BorderLayout());
        this.khung = khung;
        this.cha = cha;
        setOpaque(false);

        JPanel nut = Theme.hang(FlowLayout.LEFT, 2, FlatButton.hinh(Icons.BACK, "Quay lại", cha::veDanhSach), nutXoa, nutTamAn,
                nutSao, FlatButton.hinh(Icons.REPLY, "Trả lời", () -> khung.thu.traLoi(thu, false)), nutChuaDoc, nutKhoiPhuc, nutHuyHen);
        nut.setBorder(Theme.le(4, 12, 4, 12));
        add(nut, "North");

        thuMuc.setBorder(Theme.le(2, 8, 2, 8));
        diaChi.setBorder(Theme.le(0, 6, 0, 0));
        JPanel nhanThuMuc = Theme.hang(FlowLayout.LEFT, 12, new RoundPanel(new Color(0xE8EAED), null, 8, thuMuc));
        nhanThuMuc.setBorder(Theme.le(6, 0, 0, 0));
        JComponent avatar = Theme.hinh(52, 40, g -> Theme.avatar(g, ten.getText(), 0, 0, 40, false));

        JPanel traLoi = Theme.hang(FlowLayout.LEFT, 0,
                new FlatButton("Trả lời", Icons.REPLY, FlatButton.Kieu.VIEN, () -> khung.thu.traLoi(thu, false)),
                Box.createHorizontalStrut(8),
                nutTatCa, Box.createHorizontalStrut(8),
                new FlatButton("Chuyển tiếp", Icons.FORWARD, FlatButton.Kieu.VIEN, () -> khung.thu.chuyenTiep(thu)));
        traLoi.setBorder(Theme.le(28, 52, 24, 0));

        Page trang = new Page(Theme.le(8, 28, 8, 28));
        trang.add(Theme.khung(Theme.le(0, 0, 18, 0), "Center", tieuDe, "East", nhanThuMuc));
        trang.add(Theme.khung(null, "West", avatar, "East", ngay,
                "Center", Theme.cot(null, Theme.hang(FlowLayout.LEFT, 0, ten, diaChi), den)));
        trang.add(Theme.khung(Theme.le(16, 52, 0, 0), "Center", noiDung));
        trang.add(tep);
        trang.add(traLoi);
        add(Theme.cuon(trang), "Center");
    }

    private void tamAn() { cha.menuTamAn(thu, nutTamAn, 0, nutTamAn.getHeight()); }

    void hien(Mail m) {
        boolean thuKhac = thu == null || !thu.uid.equals(m.uid);
        thu = m;
        tieuDe.setText(Theme.thayEmoji(m.tieuDeHien()));
        thuMuc.setText(switch (m.hopThu) {
            case "SENT" -> "Đã gửi";
            case "TRASH" -> "Thùng rác";
            case "SCHEDULED" -> "Đã lên lịch";
            default -> "Hộp thư đến";
        });
        ten.setText(m.cuaMinh() ? "Tôi" : Mail.tenNgan(m.nguoiGui));
        diaChi.setText("<" + m.nguoiGui + ">");
        den.setText("tới " + (m.cuaMinh() ? Mail.tenNgan(m.nguoiNhan) : "tôi")
                + (m.cc.isEmpty() ? "" : "   •   Cc: " + Mail.tenNgan(m.cc))
                + (m.bcc.isEmpty() ? "" : "   •   Bcc: " + Mail.tenNgan(m.bcc)));
        ngay.setText(m.isScheduled() ? "Sẽ gửi lúc " + Mail.gioNgay(m.guiLuc) : m.ngayDai());
        if (thuKhac) {
            noiDung.setText(Theme.thayEmoji(m.noiDung));
            noiDung.setCaretPosition(0);
        }

        nutXoa.setToolTipText(m.isTrash() ? "Xóa vĩnh viễn" : "Chuyển vào thùng rác");
        nutSao.doiHinh(m.coSao ? Icons.STAR_FILLED : Icons.STAR, m.coSao ? Theme.VANG : Theme.CHU_PHU);
        nutTamAn.setVisible(MailPanel.tamAnDuoc(m));
        nutChuaDoc.setVisible(m.isInbox());
        nutKhoiPhuc.setVisible(m.isTrash());
        nutHuyHen.setVisible(m.isScheduled());
        nutTatCa.setVisible((m.nguoiNhan + m.cc).contains(","));             // chi co nghia khi thu gui cho nhieu nguoi

        tep.removeAll();
        if (!m.tep.isEmpty()) tep.add(Theme.nhan(m.tep.size() + " tệp đính kèm", Font.BOLD, 13, Theme.CHU_PHU));
        for (Mail.Tep t : m.tep) {
            tep.add(Theme.cach(6));
            tep.add(new OTep(t));
        }
        revalidate();
        repaint();
    }

    /** [FR12] 1 tep dinh kem: ten, dung luong; bam vao de tai ve. */
    private final class OTep extends PaintButton {
        private final String tenTep, dungLuong;

        OTep(Mail.Tep t) {
            super(0, 40, () -> khung.thu.luuTep(t));
            tenTep = t.ten();
            dungLuong = Mail.coChu(t.kichThuoc());
            setToolTipText("Tải xuống " + tenTep);
            Dimension d = new Dimension(Math.min(380, 118 + rong(tenTep, 13) + rong(dungLuong, 12)), 40);
            setPreferredSize(d);
            setMaximumSize(d);
        }

        private int rong(String s, int co) { return getFontMetrics(Theme.font(Font.PLAIN, co)).stringWidth(s); }

        @Override protected void ve(Graphics2D g, int w, int h) {
            g.setColor(reChuot ? Theme.NEN_PHU : Color.WHITE);
            g.fillRoundRect(0, 0, w - 1, h - 1, 20, 20);
            g.setColor(Theme.VIEN);
            g.drawRoundRect(0, 0, w - 1, h - 1, 20, 20);
            Icons.ATTACH.ve(g, 12, 11, 18, Theme.CHU_PHU);
            Icons.DOWNLOAD.ve(g, w - 34, 10, 20, reChuot ? Theme.XANH : Theme.CHU_PHU);
            int xCo = w - 44 - rong(dungLuong, 12);
            g.setFont(Theme.font(Font.PLAIN, 12));
            g.setColor(Theme.CHU_PHU);
            Theme.chu(g, dungLuong, xCo, h);
            g.setFont(Theme.font(Font.PLAIN, 13));
            g.setColor(Theme.CHU);
            Theme.chu(g, Theme.vua(tenTep, g.getFontMetrics(), xCo - 48), 38, h);
        }
    }
}
