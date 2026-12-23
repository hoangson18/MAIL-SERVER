package mailclient.ui;

import java.awt.*;
import javax.swing.*;

import mailclient.model.Mail;

/** Ve 1 dong trong danh sach thu: sao | nguoi gui | tieu de - trich doan | ngay (re chuot thi thay bang dong ho + thung rac). */
class MailRow extends JComponent implements ListCellRenderer<Mail> {
    static final int X_SAO = 44, X_RAC = 56, X_DONG_HO = 92;       // ranh gioi cac vung bam (X_RAC, X_DONG_HO tinh tu mep phai)

    private final MailPanel cha;
    private Mail m;
    private boolean re, chuaDoc;

    MailRow(MailPanel cha) { this.cha = cha; }

    @Override public Component getListCellRendererComponent(JList<? extends Mail> ds, Mail m, int dong, boolean chon, boolean focus) {
        this.m = m;
        re = cha.dangRe(dong);
        chuaDoc = cha.chuaDoc(m);
        return this;
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = Theme.muot(g0);
        int w = getWidth(), h = getHeight();
        g.setColor(chuaDoc || re ? Color.WHITE : Theme.NEN_PHU);
        g.fillRect(0, 0, w, h);
        g.setColor(re ? Theme.VIEN : Theme.KE);
        g.fillRect(0, h - 1, w, 1);
        (m.coSao ? Icons.STAR_FILLED : Icons.STAR).ve(g, 14, 12, 18, m.coSao ? Theme.VANG : new Color(0xC4C7C5));

        int mepPhai = re ? veNut(g, w) : veNgay(g, w, h);

        g.setFont(Theme.font(chuaDoc ? Font.BOLD : Font.PLAIN, 14));
        FontMetrics fm = g.getFontMetrics();
        Color mauChu = chuaDoc ? Theme.CHU : new Color(0x444746);
        g.setColor(m.isDraft() ? Theme.DO : mauChu);
        Theme.chu(g, Theme.vua(nguoi(), fm, 190), 48, h);

        g.setColor(mauChu);
        int x = 250, rongTieuDe = Theme.chu(g, Theme.vua(m.tieuDeHien(), fm, mepPhai - x), x, h);
        if (m.trichDoan.isEmpty() || mepPhai - x - rongTieuDe < 50) { g.dispose(); return; }
        g.setFont(Theme.font(Font.PLAIN, 14));
        g.setColor(Theme.CHU_PHU);
        Theme.chu(g, Theme.vua("  -  " + m.trichDoan, g.getFontMetrics(), mepPhai - x - rongTieuDe), x + rongTieuDe, h);
        g.dispose();
    }

    private String nguoi() {
        if (m.isDraft()) return "Bản nháp";
        if (!m.cuaMinh()) return Mail.tenNgan(m.nguoiGui);
        String den = Mail.tenNgan(m.nguoiNhan);
        return "Đến: " + (den.isEmpty() ? "(chưa có người nhận)" : den);
    }

    /** Tra ve mep phai con lai cho tieu de. */
    private int veNut(Graphics2D g, int w) {
        Icons.TRASH.ve(g, w - 44, 11, 20, Theme.CHU_PHU);
        if (!MailPanel.tamAnDuoc(m)) return w - X_RAC;
        Icons.CLOCK.ve(g, w - 80, 11, 20, Theme.CHU_PHU);
        return w - X_DONG_HO;
    }

    private int veNgay(Graphics2D g, int w, int h) {
        long moc = m.isScheduled() ? m.guiLuc : m.isSnoozed() ? m.anDen : 0;
        String ngay = moc > 0 ? Mail.gioNgay(moc) : m.ngayNgan();
        g.setFont(Theme.font(chuaDoc ? Font.BOLD : Font.PLAIN, 12));
        g.setColor(moc > 0 ? Theme.XANH : chuaDoc ? Theme.CHU : Theme.CHU_PHU);
        int x = w - 20 - g.getFontMetrics().stringWidth(ngay);
        Theme.chu(g, ngay, x, h);
        if (m.tep.isEmpty()) return x - 16;
        Icons.ATTACH.ve(g, x - 24, 13, 16, Theme.CHU_PHU);
        return x - 32;
    }
}
