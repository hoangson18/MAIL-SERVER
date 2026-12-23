package mailclient.ui;

import java.awt.*;
import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.Calendar;
import java.util.Date;
import java.util.function.Consumer;
import java.util.function.LongConsumer;
import java.util.stream.Stream;
import javax.swing.*;

/** Menu noi viet gon: new QuickMenu().tieuDe("...").muc("Xóa", this::xoa).hien(nut, 0, 0). */
class QuickMenu extends JPopupMenu {
    /** Bang chon hien 16 hinh dau tien ma may ve duoc: Windows ve duoc het, Linux thieu hinh nao thi lay hinh sau bu vao. */
    private static final String[] EMOJI = "😀 😂 😊 😍 😘 😎 🤔 😢 😡 👍 👏 🙏 🎉 ❤ 🔥 ✅ 😉 😜 😭 😱 😇 ✌".split(" ");

    QuickMenu muc(String chu, Runnable viec) {
        add(chu).addActionListener(e -> viec.run());
        return this;
    }

    /** Dong chu xam khong bam duoc + duong ke. */
    QuickMenu tieuDe(String chu) {
        add(chu).setEnabled(false);
        addSeparator();
        return this;
    }

    void hien(Component neo, int x, int y) { show(neo, x, y); }
    void hienPhiaTren(Component neo) { show(neo, 0, -getPreferredSize().height - 4); }

    /** Cac moc gio dung chung cho tam an [FR16] va hen gio gui [FR20]. */
    QuickMenu mocGio(LongConsumer chon) {
        ZonedDateTime bayGio = ZonedDateTime.now(), sang8h = bayGio.with(LocalTime.of(8, 0));
        ZonedDateTime[] moc = {bayGio.plusHours(1), bayGio.plusHours(3), sang8h.plusDays(1),
                sang8h.with(TemporalAdjusters.next(DayOfWeek.MONDAY))};
        String[] chu = {"1 giờ nữa", "3 giờ nữa", "Ngày mai, 08:00", "Thứ Hai tuần sau, 08:00"};
        for (int i = 0; i < moc.length; i++) {
            long luc = moc[i].toInstant().toEpochMilli();
            muc(chu[i], () -> chon.accept(luc));
        }
        return muc("Chọn ngày giờ…", () -> {
            Date macDinh = Date.from(bayGio.plusMinutes(5).toInstant());
            JSpinner o = new JSpinner(new SpinnerDateModel(macDinh, new Date(), null, Calendar.MINUTE));
            o.setEditor(new JSpinner.DateEditor(o, "HH:mm  dd/MM/yyyy"));
            Component cuaSo = SwingUtilities.getWindowAncestor(getInvoker());
            int nut = JOptionPane.showConfirmDialog(cuaSo, o, "Chọn ngày giờ",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (nut == JOptionPane.OK_OPTION) chon.accept(((Date) o.getValue()).getTime());
        });
    }

    /** [FR04] Bang chon bieu tuong cam xuc, mo phia tren nut `neo`. */
    static void emoji(Component neo, Consumer<String> chon) {
        QuickMenu menu = new QuickMenu();
        JPanel luoi = new JPanel(new GridLayout(2, 8, 2, 2));
        luoi.setBorder(Theme.le(6, 6, 6, 6));
        for (String e : Stream.of(EMOJI).filter(Theme::veDuoc).limit(16).toList()) {
            JButton b = new JButton(e);
            b.setFont(Theme.font(Font.PLAIN, 18));
            b.setBorder(Theme.le(6, 8, 6, 8));
            b.setContentAreaFilled(false);
            b.addActionListener(a -> { menu.setVisible(false); chon.accept(e); });
            luoi.add(b);
        }
        menu.add(luoi);
        menu.hienPhiaTren(neo);
    }
}
