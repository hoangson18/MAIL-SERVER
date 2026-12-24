package mailclient.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.Files;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.*;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.Timer;

import mailclient.Config;
import mailclient.DuLieu.*;
import mailclient.giaothuc.Chat.*;
import mailclient.giaothuc.CuocGoi.*;
import mailclient.ui.DoDungChung.*;
import mailclient.ui.ManThu.*;

/**
 * GIAO DIEN MAN HINH CHAT, NHOM VA CUA SO GOI.
 *   ChatController  bam nut, nhan lenh tu server thi lam gi (goi ChatClient, VoiceClient)
 *   ChatPanel       danh sach + khung chat       ChatBubble    ve 1 tin nhan
 *   GroupDialog     tao nhom, them nguoi         CallDialog    cua so goi thoai, goi video
 */
public final class ManChat {
    private ManChat() {}

    // ====================================================================================================
    // BAM NUT, NHAN LENH THI LAM GI
    // ====================================================================================================

    /**
     * [FR10][FR11][FR18] Phan xu ly cua chat: giu ket noi, doc cac lenh server day xuong (ham xuLy), nho ai online,
     * co nhung nhom nao, tin nhan nao. ChatPanel chi viec ve lai tu du lieu o day.
     *
     * Moi cuoc tro chuyen co 1 "khoa": "*" = tat ca moi nguoi, "#12" = nhom so 12, con lai la ten nguoi dung.
     */
    static class ChatController {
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

        void batDau(Account tk) {
            this.tk = tk;
            for (Map<?, ?> m : List.of(online, nhom, tin, chuaDoc)) m.clear();
            ketNoi();
        }

        void doiTaiKhoan(Account tk) { this.tk = tk; }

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

        void ketThuc() {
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

    // ====================================================================================================
    // VE MAN HINH
    // ====================================================================================================

    /** [FR10][FR11] Man hinh Chat va Nhom: cot trai = nguoi / nhom, giua = cuoc tro chuyen dang mo. Xu ly o ChatController. */
    static class ChatPanel extends JPanel {
        ChatController dieuKhien;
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

        ChatPanel(MainFrame khung) {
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
        void hienThi(boolean dangMo, boolean nhom) {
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

        void loc(String boLoc) { this.boLoc = boLoc.trim(); veDanhSach(); }
        void anHienThanhBen() { cotTrai.setVisible(!cotTrai.isVisible()); }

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

    /** Dung thanh phan hien 1 tin nhan: dong su kien o giua, hoac "ten + gio" va bong bong chu / tep / anh (kieu Messenger). */
    static final class ChatBubble {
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

    /** [FR11] Hop thoai tao nhom / them nguoi: (ten nhom) + o tim + danh sach tick chon. */
    static final class GroupDialog extends JDialog {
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

    /** [FR18] Cua so goi nhom: moi nguoi 1 o (hinh camera hoac avatar). Goi thoai chi khac goi video o cho chua bat camera. */
    static class CallDialog extends JDialog {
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
        CallDialog(JFrame cha, String nhom, String nguoiGoi, boolean video, Runnable khiNghe, Runnable khiTat) {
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
        void noiMay(String minh, VoiceClient duongTruyen) {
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
        void datNguoi(List<String> ds) {
            soNguoi = ds.size();
            luoi.removeAll();
            ((GridLayout) luoi.getLayout()).setColumns((int) Math.ceil(Math.sqrt(soNguoi)));
            for (String ten : ds) luoi.add(Theme.hinh(RONG, CAO, g -> veNguoi(g, ten)));
            pack();
            setLocationRelativeTo(getOwner());
        }

        void datHinh(String ten, BufferedImage anh) {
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
}
