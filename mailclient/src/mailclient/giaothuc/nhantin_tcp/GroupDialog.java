// NHOM CHAT: hop thoai tao nhom, them nguoi (lenh GCREATE, GADD cua kenh chat TCP)
package mailclient.giaothuc.nhantin_tcp;

import java.awt.*;
import java.util.*;
import java.util.List;
import javax.swing.*;

import mailclient.DuLieu.*;
import mailclient.ui.DoDungChung.*;

/** [FR11] Hop thoai tao nhom / them nguoi: (ten nhom) + o tim + danh sach tick chon. */
public final class GroupDialog extends JDialog {
    record KetQua(String tenNhom, List<String> nguoi) {}

    private final HintField ten = Theme.vienNhap(new HintField("Tên nhóm")), oTim = Theme.vienNhap(new HintField("Tìm người dùng"));
    private final JLabel loi = Theme.nhan(" ", Font.PLAIN, 13, Theme.DO);
    private final Page ds = new Page(null);
    private final boolean hoiTen;
    private KetQua ketQua;

    /** hoiTen = true: tao nhom moi; false: chi chon them nguoi. Tra ve null neu bam Huy. */
    static KetQua hoi(JFrame cha, boolean hoiTen, String moTa, Collection<String> ungVien) {
        GroupDialog d = new GroupDialog(cha, hoiTen, moTa, ungVien);
        d.setVisible(true);                                              // modal: dung o day toi khi dong
        return d.ketQua;
    }

    private GroupDialog(JFrame cha, boolean hoiTen, String moTa, Collection<String> ungVien) {
        super(cha, hoiTen ? "Tạo nhóm mới" : "Thêm người vào nhóm", true);
        this.hoiTen = hoiTen;
        for (String nguoi : ungVien) {
            JCheckBox o = new JCheckBox(nguoi);
            o.setOpaque(false);
            o.setBorder(Theme.le(7, 4, 7, 4));
            ds.add(o);
        }
        JScrollPane cuon = Theme.cuon(ds);
        cuon.setPreferredSize(new Dimension(380, 210));
        cuon.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, Theme.KE));
        ten.setVisible(hoiTen);
        Theme.khiGo(oTim, () -> {
            String tim = Mail.boDau(oTim.getText().trim());
            for (Component o : ds.getComponents()) o.setVisible(Mail.boDau(((JCheckBox) o).getText()).contains(tim));
        });

        FlatButton nutXong = new FlatButton(hoiTen ? "Tạo nhóm" : "Thêm", null, FlatButton.Kieu.XANH, this::xong);
        JPanel goc = Theme.cot(Theme.le(24, 28, 20, 28), Theme.nhan(getTitle(), Font.PLAIN, 22, Theme.CHU), Theme.cach(4),
                Theme.nhan(moTa, Font.PLAIN, 13, Theme.CHU_PHU), Theme.cach(16),
                ten, Theme.cach(hoiTen ? 10 : 0), oTim, Theme.cach(8), cuon,
                Theme.cach(8), loi, Theme.cach(6),
                Theme.hang(FlowLayout.RIGHT, 8, new FlatButton("Hủy", null, FlatButton.Kieu.CHU, this::dispose), nutXong));
        goc.setOpaque(true);
        setContentPane(goc);
        getRootPane().setDefaultButton(nutXong);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
        setResizable(false);
        setLocationRelativeTo(cha);
    }

    private void xong() {
        List<String> chon = new ArrayList<>();
        for (Component o : ds.getComponents()) if (((JCheckBox) o).isSelected()) chon.add(((JCheckBox) o).getText());
        if (hoiTen && ten.getText().isBlank()) loi.setText("Hãy nhập tên nhóm");
        else if (!hoiTen && chon.isEmpty()) loi.setText("Hãy chọn ít nhất một người");
        else {
            ketQua = new KetQua(ten.getText().trim(), chon);
            dispose();
        }
    }
}
