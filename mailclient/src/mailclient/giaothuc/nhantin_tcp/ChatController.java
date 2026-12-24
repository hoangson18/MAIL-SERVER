// XU LY NUT BAM CUA MAN HINH CHAT, NHOM, GOI va cac lenh server day xuong (ham xuLy)
package mailclient.giaothuc.nhantin_tcp;

import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.Files;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.Timer;

import mailclient.Config;
import mailclient.DuLieu.*;
import mailclient.giaothuc.goi_udp.CallDialog;
import mailclient.giaothuc.goi_udp.VoiceClient;
import mailclient.giaothuc.nhanthu_pop3.MailController;
import mailclient.ui.DoDungChung.*;
import mailclient.ui.MainFrame;

/**
 * [FR10][FR11][FR18] Phan xu ly cua chat: giu ket noi, doc cac lenh server day xuong (ham xuLy), nho ai online,
 * co nhung nhom nao, tin nhan nao. ChatPanel chi viec ve lai tu du lieu o day.
 *
 * Moi cuoc tro chuyen co 1 "khoa": "*" = tat ca moi nguoi, "#12" = nhom so 12, con lai la ten nguoi dung.
 */
public class ChatController {
    record Nhom(String ten, List<String> thanhVien) {}

    final Map<String, Boolean> online = new TreeMap<>();                 // ten nguoi dung -> co dang online khong
    final Map<String, Nhom> nhom = new HashMap<>();                      // khoa nhom -> thong tin nhom
    final Map<String, List<ChatMessage>> tin = new HashMap<>();          // khoa -> cac tin da co
    final Map<String, Integer> chuaDoc = new HashMap<>();                // khoa -> so tin chua doc

    private final MainFrame khung;
    private final ChatPanel man;
    private final Set<String> daXinLichSu = new HashSet<>(), dangRoi = new HashSet<>();
    private final List<ChatMessage> lichSu = new ArrayList<>();          // cac dong HIST / GHIST dang nhan do
    private final Timer henNoiLai = new Timer(5000, e -> ketNoi());
    private Account tk;
    private ChatClient mang;                                             // null = chua ket noi
    private int lanNoi;                                                  // tang moi lan ket noi, de bo qua su kien cua ket noi cu
    private CallDialog cuocGoi;                                          // null = khong co cuoc goi
    private String khoaGoi;                                              // nhom cua cuoc goi do

    ChatController(MainFrame khung, ChatPanel man) {
        this.khung = khung;
        this.man = man;
        henNoiLai.setRepeats(false);
    }

    // ============================== ket noi ==============================

    public void batDau(Account tk) {
        this.tk = tk;
        for (Map<?, ?> m : List.of(online, nhom, tin, chuaDoc)) m.clear();
        ketNoi();
    }

    public void doiTaiKhoan(Account tk) { this.tk = tk; }

    /** Goi khi dang nhap, khi bam "Ket noi lai", va tu dong 5 giay sau khi rot mang [FR24]. */
    void ketNoi() {
        ketThuc();
        int lan = lanNoi;
        Account tk = this.tk;
        man.trangThai("Đang kết nối chat...", false);
        new Thread(() -> {
            try {
                ChatClient c = new ChatClient(tk, new ChatClient.Listener() {
                    @Override public void nhan(String lenh, String thamSo) { trenGiaoDien(lan, () -> xuLy(lenh, thamSo)); }
                    @Override public void dong(String lyDo, boolean biDa) {
                        trenGiaoDien(lan, () -> matKetNoi("Đã ngắt chat: " + lyDo, !biDa));
                    }
                });
                SwingUtilities.invokeLater(() -> { if (lan == lanNoi) daNoi(c); else c.close(); });
            } catch (IOException e) {
                trenGiaoDien(lan, () -> matKetNoi("Không kết nối được chat: " + e.getMessage(), true));
            }
        }, "chat-ket-noi").start();
    }

    private void trenGiaoDien(int lan, Runnable viec) { SwingUtilities.invokeLater(() -> { if (lan == lanNoi) viec.run(); }); }

    private void daNoi(ChatClient c) {
        mang = c;
        daXinLichSu.clear();
        man.trangThai("Đã kết nối với tư cách " + tk.ten(), true);
        man.veLai();
    }

    private void matKetNoi(String lyDo, boolean tuNoiLai) {
        ketThuc();
        man.trangThai(lyDo, false);
        if (tuNoiLai) henNoiLai.start();
    }

    private void gui(String dong) { if (mang != null) mang.gui(dong); else khung.thongBao("Chưa kết nối chat"); }

    public void ketThuc() {
        lanNoi++;
        henNoiLai.stop();
        dongCuocGoi();
        if (mang != null) mang.close();
        mang = null;
    }

    // ============================== doc lenh tu server ==============================

    private void xuLy(String lenh, String thamSo) {
        String[] p = thamSo.split(" ", 2);
        String dau = p[0], sau = p.length > 1 ? p[1] : "";
        switch (lenh) {
            case "USERS" -> {                                            // an:1,binh:0 : den dau tien sau khi dang nhap
                online.clear();
                nhom.clear();                                            // server gui lai GINFO cua tung nhom ngay sau day
                for (String s : thamSo.split(",")) online.put(s.substring(0, s.length() - 2), s.endsWith("1"));
                online.remove(tk.ten());
                man.veKhung();
            }
            case "ONLINE", "OFFLINE" -> { online.put(dau, lenh.equals("ONLINE")); man.veKhung(); }
            case "MSG", "HIST" -> {                                      // tu den luc noidung
                String[] c = thamSo.split(" ", 4);
                String khoa = c[1].equals("*") ? "*" : c[0].equals(tk.ten()) ? c[1] : c[0];
                nhanTin(khoa, new ChatMessage(c[0], Long.parseLong(c[2]), "MSG", c[3]), lenh.equals("HIST"));
            }
            case "GMSG", "GHIST" -> {                                    // id tu luc loai noidung
                String[] c = thamSo.split(" ", 5);
                ChatMessage t = new ChatMessage(c[1], Long.parseLong(c[2]), c[3], c.length > 4 ? c[4] : "");
                nhanTin("#" + c[0], t, lenh.equals("GHIST"));
            }
            case "HISTEND" -> xongLichSu(dau);
            case "GHISTEND" -> xongLichSu("#" + dau);
            case "GINFO" -> {                                            // id a,b,c ten
                String[] c = thamSo.split(" ", 3);
                nhom.put("#" + c[0], new Nhom(c[2], List.of(c[1].split(","))));
                man.veKhung();
            }
            case "GGONE" -> roiHan("#" + dau);
            case "GOPEN" -> man.moNhomMoi("#" + dau);
            case "NEWMAIL" -> {                                          // [FR09]
                khung.thu.taiLai();
                khung.thongBao("Thư mới từ " + Mail.tenNgan(dau) + ": " + sau, "Mở", () -> {
                    khung.bang.mo(DashboardPanel.Muc.THU);
                    khung.hopThu.moHopThuDen();
                });
            }
            case "MAILSENT" -> {                                         // [FR20]
                khung.thu.taiLai();
                khung.thongBao("Đã gửi thư hẹn giờ: " + thamSo);
            }
            case "CALL" -> {                                             // id tu THOAI|VIDEO
                String[] c = sau.split(" ");
                if (cuocGoi == null) moCuocGoi("#" + dau, c[0], c[1].equals("VIDEO"));
                else gui("HANGUP " + dau);                               // dang ban cuoc khac: tu choi luon
            }
            case "CALLOK" -> { if (dangGoi("#" + dau)) noiMay(Long.parseLong(sau)); }
            case "CALLWHO" -> { if (dangGoi("#" + dau)) cuocGoi.datNguoi(List.of(sau.split(","))); }
            case "CALLEND" -> {
                if (!dangGoi("#" + dau)) return;
                dongCuocGoi();
                khung.thongBao(sau.isEmpty() ? "Cuộc gọi nhóm " + ten("#" + dau) + " đã kết thúc"
                        : "Nhóm " + ten("#" + dau) + " không có ai đang online và rảnh");
            }
            case "ERR" -> khung.thongBao("Lỗi: " + thamSo);
            default -> { }                                               // OK, PONG
        }
    }

    // ============================== tin nhan ==============================

    private void nhanTin(String khoa, ChatMessage t, boolean laLichSu) {
        if (laLichSu) { lichSu.add(t); return; }
        tin.computeIfAbsent(khoa, k -> new ArrayList<>()).add(t);
        man.themTin(khoa);
        if (t.tu().equals(tk.ten()) || man.dangXem(khoa)) return;
        if (!t.laSuKien()) chuaDoc.merge(khoa, 1, Integer::sum);
        else if (!t.loai().equals("ADD") || !List.of(t.noiDung().split(",")).contains(tk.ten())) return;

        String chu = t.laSuKien() ? t.tu() + " đã thêm bạn vào nhóm" : (khoa.equals(t.tu()) ? "" : t.tu() + ": ") + t.tomTat();
        khung.thongBao(ten(khoa) + ": " + chu, "Mở", () -> {
            khung.bang.mo(khoa.startsWith("#") ? DashboardPanel.Muc.NHOM : DashboardPanel.Muc.CHAT);
            man.mo(khoa);
        });
        man.veKhung();
    }

    /** Xoa so chua doc; lan dau mo thi xin lich su tu server. */
    void daXem(String khoa) {
        chuaDoc.remove(khoa);
        if (mang == null || !daXinLichSu.add(khoa)) return;
        gui(khoa.startsWith("#") ? "GHISTORY " + khoa.substring(1) : "HISTORY " + khoa);
    }

    /** Ghep lich su voi tin moi den trong luc cho; tin nao co o ca 2 noi thi chi giu 1. */
    private void xongLichSu(String khoa) {
        Set<ChatMessage> gop = new LinkedHashSet<>(lichSu);
        gop.addAll(tin.getOrDefault(khoa, List.of()));
        List<ChatMessage> kq = new ArrayList<>(gop);
        kq.sort(Comparator.comparingLong(ChatMessage::luc));
        tin.put(khoa, kq);
        lichSu.clear();
        man.veLai();
    }

    void guiTin(String khoa, String noiDung) {
        String lenh = khoa.equals("*") ? "ALL" : khoa.startsWith("#") ? "GMSG " + khoa.substring(1) : "MSG " + khoa;
        gui(lenh + " " + noiDung);
    }

    /** [FR12] Gui tep qua chat (toi da 500 KB vi nam gon trong 1 tin nhan). */
    void guiTep(String khoa) {
        JFileChooser hop = new JFileChooser();
        hop.setDialogTitle("Chọn tệp để gửi (tối đa 500 KB)");
        if (hop.showOpenDialog(khung) != JFileChooser.APPROVE_OPTION) return;
        File f = hop.getSelectedFile();
        if (f.length() > Config.TEP_CHAT_TOI_DA) { khung.thongBao("Tệp quá lớn: tối đa 500 KB cho tin nhắn chat"); return; }
        try { guiTin(khoa, ChatMessage.dongGoiTep(f.getName(), Files.readAllBytes(f.toPath()))); }
        catch (IOException e) { khung.thongBao("Không đọc được tệp " + f.getName()); }
    }

    void luuTep(ChatMessage t) {
        File dich = MailController.chonNoiLuu(khung, t.tenTep());
        if (dich == null) return;
        try {
            Files.write(dich.toPath(), t.duLieuTep());
            khung.thongBao("Đã lưu " + dich.getName());
        } catch (IOException | IllegalArgumentException e) {
            khung.thongBao("Không lưu được tệp: " + e.getMessage());
        }
    }

    // ============================== [FR11] nhom ==============================

    void taoNhom() {
        String moTa = "Chọn những người sẽ ở trong nhóm. Bạn luôn là thành viên.";
        GroupDialog.KetQua kq = GroupDialog.hoi(khung, true, moTa, online.keySet());
        if (kq != null) gui("GCREATE " + (kq.nguoi().isEmpty() ? "-" : String.join(",", kq.nguoi())) + " " + kq.tenNhom());
    }

    void themNguoi(String khoa) {
        List<String> ungVien = new ArrayList<>(online.keySet());
        ungVien.removeAll(nhom.get(khoa).thanhVien());
        if (ungVien.isEmpty()) { khung.thongBao("Mọi người đều đã ở trong nhóm này"); return; }
        String moTa = ten(khoa) + " — người được thêm sẽ nhận thông báo từ nhóm.";
        GroupDialog.KetQua kq = GroupDialog.hoi(khung, false, moTa, ungVien);
        if (kq != null) gui("GADD " + khoa.substring(1) + " " + String.join(",", kq.nguoi()));
    }

    void roiNhom(String khoa) {
        String hoi = "Rời khỏi nhóm \"" + ten(khoa) + "\"?\nBạn sẽ không nhận tin nhắn hay thông báo nào từ nhóm này nữa.";
        int nut = JOptionPane.showConfirmDialog(khung, hoi, "Rời nhóm",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        if (nut != JOptionPane.OK_OPTION) return;
        dangRoi.add(khoa);
        gui("GLEAVE " + khoa.substring(1));
    }

    /** Server xac nhan minh khong con trong nhom. */
    private void roiHan(String khoa) {
        String ten = ten(khoa);
        boolean tuRoi = dangRoi.remove(khoa);
        if (dangGoi(khoa)) dongCuocGoi();
        if (nhom.remove(khoa) == null) return;
        tin.remove(khoa);
        chuaDoc.remove(khoa);
        daXinLichSu.remove(khoa);
        khung.thongBao(tuRoi ? "Bạn đã rời nhóm \"" + ten + "\" và sẽ không nhận thông báo từ nhóm này nữa"
                : "Bạn không còn là thành viên của nhóm \"" + ten + "\"");
        man.veLai();
    }

    /** Ten hien thi cua 1 cuoc tro chuyen. */
    String ten(String khoa) {
        return khoa.equals("*") ? "Tất cả mọi người" : nhom.containsKey(khoa) ? nhom.get(khoa).ten() : khoa;
    }

    // ============================== [FR18] goi thoai, goi video trong nhom ==============================

    /** Nhom dang co cuoc goi thi vao luon cuoc do, chua co thi server do chuong moi thanh vien. */
    void goi(String khoa, boolean video) {
        if (cuocGoi != null || mang == null) return;
        moCuocGoi(khoa, null, video);
        gui("CALL " + khoa.substring(1) + (video ? " VIDEO" : " THOAI"));
    }

    /** nguoiGoi = null: chinh minh goi di. */
    private void moCuocGoi(String khoa, String nguoiGoi, boolean video) {
        khoaGoi = khoa;
        cuocGoi = new CallDialog(khung, ten(khoa), nguoiGoi, video, () -> gui("ACCEPT " + khoa.substring(1)), this::tatMay);
        cuocGoi.setVisible(true);
    }

    private boolean dangGoi(String khoa) { return cuocGoi != null && khoa.equals(khoaGoi); }

    /** Server cho vao cuoc goi: tu day tieng va hinh di qua UDP, kem ma cuoc goi. */
    private void noiMay(long ma) {
        CallDialog hop = cuocGoi;
        hop.noiMay(tk.ten(), new VoiceClient(tk.mayChu(), ma, new VoiceClient.Nghe() {
            @Override public void hinh(String ten, BufferedImage anh) { SwingUtilities.invokeLater(() -> hop.datHinh(ten, anh)); }
            @Override public void loi(String chu, boolean dut) {
                SwingUtilities.invokeLater(() -> {
                    if (hop != cuocGoi) return;                          // cuoc goi do da dong
                    if (dut) tatMay();
                    khung.thongBao(chu);
                });
            }
        }));
    }

    private void tatMay() {
        gui("HANGUP " + khoaGoi.substring(1));
        dongCuocGoi();
    }

    private void dongCuocGoi() {
        if (cuocGoi != null) cuocGoi.dispose();
        cuocGoi = null;
    }
}
