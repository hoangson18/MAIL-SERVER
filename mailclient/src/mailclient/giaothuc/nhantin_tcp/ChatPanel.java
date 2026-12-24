// NHAN TIN rieng, chung, nhom (man hinh). Giao thuc: tu thiet ke, chay tren TCP cong 5000, giu ket noi lien tuc
// Bam nut gui: ChatPanel.gui() -> ChatController.guiTin() -> ChatClient.gui("MSG ...") -> server ChatSession
package mailclient.giaothuc.nhantin_tcp;

import java.awt.*;
import java.util.*;
import java.util.List;
import javax.swing.*;

import mailclient.DuLieu.*;
import mailclient.ui.DoDungChung.*;
import mailclient.ui.MainFrame;

/** [FR10][FR11] Man hinh Chat va Nhom: cot trai = nguoi / nhom, giua = cuoc tro chuyen dang mo. Xu ly o ChatController. */
public class ChatPanel extends JPanel {
    public ChatController dieuKhien;
    private final MainFrame khung;

    // ---- cot trai ----
    private final JPanel cotTrai;
    private final JLabel tieuDeCot = Theme.nhan("", Font.PLAIN, 22, Theme.CHU);
    private final JLabel trangThai = Theme.nhan(" ", Font.PLAIN, 12, Theme.CHU_PHU);
    private final FlatButton nutTaoNhom = new FlatButton("Tạo nhóm", Icons.PLUS, FlatButton.Kieu.NHAT, () -> dieuKhien.taoNhom());
    private final FlatButton nutNoiLai = new FlatButton("Kết nối lại", null, FlatButton.Kieu.CHU, () -> dieuKhien.ketNoi());
    private final Page dsCuoc = new Page(Theme.le(0, 8, 8, 8));

    // ---- cuoc tro chuyen ----
    private final CardLayout the = new CardLayout();
    private final JPanel giua = new JPanel(the);
    private final JLabel chuTrong = Theme.nhan("Chọn một nhóm hoặc tạo nhóm mới để bắt đầu trò chuyện", Font.PLAIN, 15, Theme.CHU_PHU);
    private final JLabel ten = Theme.nhan(" ", Font.BOLD, 16, Theme.CHU), moTa = Theme.nhan(" ", Font.PLAIN, 12, Theme.CHU_PHU);
    private final FlatButton nutGoi = FlatButton.hinh(Icons.PHONE, "Gọi thoại nhóm", () -> dieuKhien.goi(dangChon(), false));
    private final FlatButton nutVideo = FlatButton.hinh(Icons.VIDEO, "Gọi video nhóm", () -> dieuKhien.goi(dangChon(), true));
    private final FlatButton nutThem = FlatButton.hinh(Icons.USER_ADD, "Thêm người vào nhóm", () -> dieuKhien.themNguoi(dangChon()));
    private final FlatButton nutRoi = FlatButton.hinh(Icons.EXIT, "Rời nhóm", () -> dieuKhien.roiNhom(dangChon()));
    private final FlatButton nutEmoji = FlatButton.hinh(Icons.EMOJI, "Chèn biểu tượng cảm xúc", 32, 18, this::chonEmoji);
    private final FlatButton nutTep = FlatButton.hinh(Icons.ATTACH, "Đính kèm tệp", 32, 18, () -> dieuKhien.guiTep(dangChon()));
    private final FlatButton nutGui = FlatButton.hinh(Icons.SEND, "Gửi tin nhắn", this::gui);
    private final Page dsTin = new Page(Theme.le(12, 16, 12, 16));
    private final JScrollPane cuonTin = Theme.cuon(dsTin);
    private final HintField oNhap = new HintField("Nhập tin nhắn");

    private boolean dangMo, cheDoNhom;                          // man hinh chat co dang hien khong, dang o Chat hay Nhom
    private String cuocChat = "*", cuocNhom;                    // cuoc chon gan nhat cua tung che do
    private String boLoc = "";

    public ChatPanel(MainFrame khung) {
        super(new BorderLayout());
        this.khung = khung;
        dieuKhien = new ChatController(khung, this);
        setOpaque(false);

        nutTaoNhom.setPreferredSize(new Dimension(140, 48));
        nutTaoNhom.setMaximumSize(new Dimension(140, 48));
        nutNoiLai.setFont(Theme.font(Font.BOLD, 12));
        nutNoiLai.setPreferredSize(new Dimension(100, 28));
        cotTrai = Theme.khung(null, "North", Theme.cot(Theme.le(14, 20, 8, 16), tieuDeCot, Theme.cach(12), nutTaoNhom),
                "Center", Theme.cuon(dsCuoc), "South", Theme.khung(Theme.le(6, 20, 12, 12), "Center", trangThai, "East", nutNoiLai));
        cotTrai.setPreferredSize(new Dimension(320, 0));

        JComponent avatar = Theme.hinh(52, 40, g ->
                Theme.avatar(g, ten.getText(), 0, 0, 40, dangChon() == null || laCuocChung(dangChon())));
        JPanel dauTrang = Theme.khung(Theme.keDuoi(Theme.le(10, 20, 10, 12)), "West", avatar, "Center", Theme.cot(null, ten, moTa),
                "East", Theme.hang(FlowLayout.RIGHT, 2, nutGoi, nutVideo, nutThem, nutRoi));
        RoundPanel thanhNhap = new RoundPanel(new Color(0xF0F2F5), null, 52, Theme.khung(Theme.le(0, 8, 0, 8),
                "West", Theme.giua(Theme.hang(FlowLayout.LEFT, 2, nutEmoji, nutTep)), "Center", oNhap, "East", Theme.giua(nutGui)));
        thanhNhap.setPreferredSize(new Dimension(10, 50));
        oNhap.setBorder(Theme.le(0, 6, 0, 6));
        oNhap.addActionListener(e -> gui());

        chuTrong.setHorizontalAlignment(SwingConstants.CENTER);
        giua.setOpaque(false);
        giua.add(chuTrong, "trong");
        giua.add(Theme.khung(null, "North", dauTrang, "Center", cuonTin,
                "South", Theme.khung(Theme.le(8, 16, 16, 16), "Center", thanhNhap)), "co");
        add(cotTrai, "West");
        add(Theme.khung(Theme.le(0, 0, 16, 16), "Center", new RoundPanel(Color.WHITE, null, 16, giua)), "Center");
        trangThai(" ", false);
        veLai();
    }

    // ============================== mo cuoc tro chuyen ==============================

    /** Khoa cua cuoc tro chuyen dang mo, null = chua chon (hoac da roi nhom do). */
    private String dangChon() { return !cheDoNhom ? cuocChat : dieuKhien.nhom.containsKey(cuocNhom) ? cuocNhom : null; }
    private static boolean laCuocChung(String khoa) { return khoa.equals("*") || khoa.startsWith("#"); }
    boolean dangXem(String khoa) { return dangMo && khoa.equals(dangChon()); }

    /** DashboardPanel bao khi chuyen qua lai giua Thu / Chat / Nhom. */
    public void hienThi(boolean dangMo, boolean nhom) {
        this.dangMo = dangMo;
        if (!dangMo) return;
        cheDoNhom = nhom;
        veLai();
    }

    void mo(String khoa) {
        if (cheDoNhom) cuocNhom = khoa; else cuocChat = khoa;
        veLai();
        oNhap.requestFocusInWindow();
    }

    /** Vua tao nhom xong: mo luon, tru khi nguoi dung da chuyen sang man hinh khac. */
    void moNhomMoi(String khoa) { if (dangMo && cheDoNhom) mo(khoa); }

    public void loc(String boLoc) { this.boLoc = boLoc.trim(); veDanhSach(); }
    public void anHienThanhBen() { cotTrai.setVisible(!cotTrai.isVisible()); }

    // ============================== ve lai tu du lieu cua ChatController ==============================

    void trangThai(String chu, boolean daNoi) {
        trangThai.setText(chu);
        trangThai.setToolTipText(chu);
        nutNoiLai.setVisible(chu.startsWith("Đã ngắt") || chu.startsWith("Không"));
        for (JComponent c : List.of(nutTaoNhom, nutGoi, nutVideo, nutThem, nutRoi, nutEmoji, nutTep, nutGui, oNhap)) c.setEnabled(daNoi);
    }

    void veLai() {
        veKhung();
        dsTin.removeAll();
        List<ChatMessage> ds = dieuKhien.tin.getOrDefault(dangChon(), List.of());
        for (int i = 0; i < ds.size(); i++) themBong(ds, i);
        xuongCuoi();
    }

    /** Ve lai moi thu tru cac tin nhan: goi khi co nguoi online / offline, nhom doi thanh vien, so chua doc doi. */
    void veKhung() {
        String khoa = dangChon();
        if (dangMo && khoa != null) dieuKhien.daXem(khoa);
        int chat = 0, nhom = 0;
        for (var e : dieuKhien.chuaDoc.entrySet()) {
            if (e.getKey().startsWith("#")) nhom += e.getValue(); else chat += e.getValue();
        }
        if (khung.bang != null) {
            khung.bang.datSo(DashboardPanel.Muc.CHAT, chat);
            khung.bang.datSo(DashboardPanel.Muc.NHOM, nhom);
        }
        veDanhSach();
        the.show(giua, khoa == null ? "trong" : "co");
        if (khoa != null) veDauTrang(khoa);
    }

    private void veDanhSach() {
        tieuDeCot.setText(cheDoNhom ? "Nhóm" : "Trò chuyện");
        nutTaoNhom.setVisible(cheDoNhom);
        dsCuoc.removeAll();
        List<String> khoa = new ArrayList<>(cheDoNhom ? dieuKhien.nhom.keySet() : dieuKhien.online.keySet());
        khoa.sort(Comparator.comparing(k -> Mail.boDau(dieuKhien.ten(k))));
        if (!cheDoNhom) khoa.add(0, "*");
        for (String k : khoa) {
            if (!Mail.boDau(dieuKhien.ten(k)).contains(Mail.boDau(boLoc))) continue;
            NavItem muc = new NavItem(dieuKhien.ten(k), moTa(k, false), dieuKhien.online.get(k), () -> mo(k));
            muc.datSo(dieuKhien.chuaDoc.getOrDefault(k, 0), true);
            muc.chon(k.equals(dangChon()));
            dsCuoc.add(muc);
        }
        if (dsCuoc.getComponentCount() == 0) {
            String chu = khoa.isEmpty() ? "Bạn chưa ở trong nhóm nào.\nBấm \"Tạo nhóm\" để mời bạn bè vào." : "Không tìm thấy.";
            JTextArea nhac = Theme.vanBan(chu, 13, Theme.CHU_PHU);
            nhac.setBorder(Theme.le(12, 12, 0, 12));
            dsCuoc.add(nhac);
        }
        dsCuoc.revalidate();
        dsCuoc.repaint();
    }

    private void veDauTrang(String khoa) {
        ten.setText(dieuKhien.ten(khoa));
        moTa.setText(moTa(khoa, true));
        for (JComponent c : List.of(nutGoi, nutVideo, nutThem, nutRoi)) c.setVisible(khoa.startsWith("#"));       // chi nhom moi co
    }

    private String moTa(String khoa, boolean dayDu) {
        if (khoa.equals("*")) return dayDu ? "Tin nhắn gửi cho mọi người đang online" : "Mọi người đang online";
        if (!khoa.startsWith("#")) return dieuKhien.online.getOrDefault(khoa, false) ? "Đang hoạt động" : "Ngoại tuyến";
        List<String> tv = new ArrayList<>(dieuKhien.nhom.get(khoa).thanhVien());
        tv.replaceAll(t -> t.equals(khung.taiKhoan().ten()) ? "Bạn" : t);
        return tv.size() + " thành viên" + (dayDu ? ": " + String.join(", ", tv) : "");
    }

    /** ChatController bao vua co 1 tin moi o cuoi cuoc tro chuyen `khoa`. */
    void themTin(String khoa) {
        if (!khoa.equals(dangChon())) return;
        List<ChatMessage> ds = dieuKhien.tin.get(khoa);
        themBong(ds, ds.size() - 1);
        xuongCuoi();
    }

    private void themBong(List<ChatMessage> ds, int i) {
        dsTin.add(ChatBubble.tao(ds.get(i), i == 0 ? null : ds.get(i - 1), khung.taiKhoan().ten(), dieuKhien::luuTep));
    }

    private void xuongCuoi() {
        dsTin.revalidate();
        dsTin.repaint();
        SwingUtilities.invokeLater(() -> cuonTin.getVerticalScrollBar().setValue(Integer.MAX_VALUE));
    }

    // ============================== o nhap ==============================

    private void gui() {
        String chu = oNhap.getText().trim();
        if (chu.isEmpty()) return;
        dieuKhien.guiTin(dangChon(), chu);
        oNhap.setText("");
    }

    private void chonEmoji() {
        QuickMenu.emoji(nutEmoji, e -> {
            oNhap.replaceSelection(e);
            oNhap.requestFocusInWindow();
        });
    }
}
