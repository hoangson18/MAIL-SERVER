package mailclient.giaothuc;

import java.awt.image.BufferedImage;
import java.io.*;
import java.net.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Consumer;
import java.util.regex.*;
import javax.imageio.ImageIO;
import javax.sound.sampled.*;

import mailclient.Config;

/**
 * GOI THOAI, GOI VIDEO NHOM (client, UDP cong 5001; server o mang khac thi di bang TCP).
 *    VoiceClient   doc micro -> gui; nhan tieng -> phat ra loa; anh lon thi chia manh 1200 byte
 *    Camera        lay anh JPEG tu webcam bang chuong trinh ffmpeg
 */
public final class CuocGoi {
    private CuocGoi() {}

    /**
     * [FR18] Truyen tieng va hinh cua cuoc goi nhom qua server.
     *   Goi gui di = loai (1 byte) + du lieu. Goi nhan ve = loai + do dai ten + ten nguoi noi + du lieu.
     *   TIENG: 20 ms 1 goi 320 byte (8000 mau/giay, 16 bit, 1 kenh = 128 kbit/s).
     *   HINH : 1 anh JPEG chia thanh nhieu manh = so anh + thu tu manh + tong so manh + toi da 1200 byte. Thieu manh thi bo anh do.
     *   Trong mang LAN: UDP, vi can nhanh. Mat vai goi chi nghe re, con cho gui lai (nhu TCP) thi tieng bi tre.
     *   Qua Internet  : TCP, vi duong ham khong cho UDP di qua. Ben nao cham thi bo bot goi cu (xem VoiceSession, phat).
     */
    public static class VoiceClient implements Closeable {
        /** Duoc goi tren luong nen, muon doi giao dien phai qua SwingUtilities.invokeLater. */
        public interface Nghe {
            void hinh(String ten, BufferedImage anh);
            /** dut = true: mat duong truyen, phai ket thuc cuoc goi; false: chi thieu micro hoac loa, van goi tiep duoc. */
            void loi(String chu, boolean dut);
        }

        private static final AudioFormat DINH_DANG = new AudioFormat(8000, 16, 1, true, false);
        private static final int CO_GOI = 320, CO_MANH = 1200, GOI_TOI_DA = 2048;
        private static final byte TIENG = 1, HINH = 2;

        /** Duong truyen 2 chieu toi server. */
        private interface Duong extends Closeable {
            void gui(byte[] goi) throws IOException;
            byte[] nhan() throws IOException;
        }

        private final Nghe nghe;
        private final Map<String, SourceDataLine> loa = new HashMap<>();   // moi nguoi 1 loa, he dieu hanh tu tron tieng
        private final Map<String, byte[][]> anhDo = new HashMap<>();       // anh dang nhan do cua tung nguoi
        private final Map<String, Byte> soAnhDo = new HashMap<>();
        private volatile Duong duong;                                      // null = dang mo
        private volatile boolean tatMic, daDong;
        private boolean loaHong;
        private byte soAnh;

        public VoiceClient(String mayChu, long ma, Nghe nghe) {
            this.nghe = nghe;
            new Thread(() -> chay(mayChu, ma), "goi-nhan").start();
        }

        public void tatMic(boolean tat) { tatMic = tat; }

        /** Mo duong truyen roi chay 2 luong: luong nay nhan tieng va hinh, luong "goi-gui" thu tieng gui di. */
        private void chay(String mayChu, long ma) {
            try (Duong d = Internet.la(mayChu) ? new DuongTcp(Internet.noi(mayChu, "VOICE " + ma))
                                               : new DuongUdp(new DatagramSocket(), InetAddress.getByName(mayChu), ma)) {
                duong = d;
                if (daDong) return;                                        // vua cup may trong luc dang mo
                new Thread(() -> guiTiengMai(d), "goi-gui").start();
                while (true) {
                    ByteBuffer goi = ByteBuffer.wrap(d.nhan());
                    try { nhan(goi); } catch (RuntimeException e) { /* goi hong: bo qua, khong de dut cuoc goi */ }
                }
            } catch (IOException e) {
                if (!daDong) nghe.loi("Mất đường truyền của cuộc gọi", true);
            } finally {
                loa.values().forEach(SourceDataLine::close);
            }
        }

        // ============================== gui ==============================

        /** Micro -> server. Tat mic thi van gui goi im lang. */
        private void guiTiengMai(Duong d) {
            byte[] goi = new byte[1 + CO_GOI];
            goi[0] = TIENG;
            try (TargetDataLine mic = AudioSystem.getTargetDataLine(DINH_DANG)) {
                mic.open(DINH_DANG, CO_GOI * 10);
                mic.start();
                while (!daDong) {
                    mic.read(goi, 1, CO_GOI);                              // cho du 20 ms tieng
                    if (tatMic) Arrays.fill(goi, 1, goi.length, (byte) 0);
                    d.gui(goi);
                }
            } catch (LineUnavailableException | IllegalArgumentException e) {
                nghe.loi("Không mở được micro, người khác sẽ không nghe thấy bạn", false);
                guiImLang(d);
            } catch (IOException e) { /* da ket thuc cuoc goi */ }
        }

        /** May khong co micro: moi giay van gui 1 goi, vi server nho dia chi cua minh nhan do. */
        private void guiImLang(Duong d) {
            try {
                for (; !daDong; Thread.sleep(1000)) d.gui(new byte[] {TIENG, 0, 0});
            } catch (IOException | InterruptedException e) { /* da ket thuc cuoc goi */ }
        }

        /** Chia 1 anh JPEG thanh cac manh vua 1 goi UDP (goi lon hon 1500 byte de bi mang bo mat). */
        public void guiHinh(byte[] jpeg) {
            Duong d = duong;
            int tong = (jpeg.length + CO_MANH - 1) / CO_MANH;
            if (d == null || tong > 127) return;
            soAnh++;
            try {
                for (int i = 0; i < tong; i++) {
                    byte[] manh = Arrays.copyOfRange(jpeg, i * CO_MANH, Math.min(jpeg.length, (i + 1) * CO_MANH));
                    d.gui(ByteBuffer.allocate(4 + manh.length).put(HINH).put(soAnh).put((byte) i).put((byte) tong).put(manh).array());
                }
            } catch (IOException e) { /* luong nhan se bao mat duong truyen */ }
        }

        // ============================== nhan ==============================

        private void nhan(ByteBuffer goi) {
            byte loai = goi.get();
            String ten = new String(lay(goi, goi.get()), StandardCharsets.UTF_8);
            if (loai == TIENG) phat(ten, lay(goi, goi.remaining()));
            else ghepHinh(ten, goi.get(), goi.get(), goi.get(), lay(goi, goi.remaining()));
        }

        private static byte[] lay(ByteBuffer goi, int soByte) {
            byte[] kq = new byte[soByte];
            goi.get(kq);
            return kq;
        }

        /** Loa con day thi bo goi nay, de tieng khong bi don lai va tre dan. */
        private void phat(String ten, byte[] tieng) {
            if (loaHong) return;
            try {
                SourceDataLine l = loa.get(ten);
                if (l == null) {
                    l = AudioSystem.getSourceDataLine(DINH_DANG);
                    l.open(DINH_DANG, CO_GOI * 10);
                    l.start();
                    loa.put(ten, l);
                }
                if (l.available() >= tieng.length) l.write(tieng, 0, tieng.length & ~1);      // 1 mau = 2 byte
            } catch (LineUnavailableException | IllegalArgumentException e) {
                loaHong = true;
                nghe.loi("Không mở được loa, bạn sẽ không nghe thấy người khác", false);
            }
        }

        /** Manh cua anh moi toi thi bo anh cu con do. Du manh thi noi lai thanh JPEG. */
        private void ghepHinh(String ten, byte so, int thuTu, int tong, byte[] manh) {
            if (!Objects.equals(soAnhDo.put(ten, so), so)) anhDo.put(ten, new byte[tong][]);
            byte[][] cacManh = anhDo.get(ten);
            cacManh[thuTu] = manh;
            if (Arrays.asList(cacManh).contains(null)) return;
            ByteArrayOutputStream jpeg = new ByteArrayOutputStream();
            for (byte[] m : cacManh) jpeg.writeBytes(m);
            BufferedImage anh = giaiMa(jpeg.toByteArray());
            if (anh != null) nghe.hinh(ten, anh);
        }

        /** null = khong phai anh. */
        public static BufferedImage giaiMa(byte[] jpeg) {
            try { return ImageIO.read(new ByteArrayInputStream(jpeg)); } catch (IOException e) { return null; }
        }

        /** Dong duong truyen thi ca 2 luong tu thoat va tra lai micro, loa. */
        @Override public void close() {
            daDong = true;
            try { if (duong != null) duong.close(); } catch (IOException e) { /* da dong */ }
        }

        // ============================== 2 loai duong truyen ==============================

        /** Moi goi UDP kem 8 byte ma cuoc goi, vi cac goi doc lap voi nhau. */
        private record DuongUdp(DatagramSocket socket, InetAddress mayChu, long ma) implements Duong {
            @Override public void gui(byte[] goi) throws IOException {
                byte[] ra = ByteBuffer.allocate(8 + goi.length).putLong(ma).put(goi).array();
                socket.send(new DatagramPacket(ra, ra.length, mayChu, Config.CONG_UDP));
            }
            @Override public byte[] nhan() throws IOException {
                DatagramPacket goi = new DatagramPacket(new byte[GOI_TOI_DA], GOI_TOI_DA);
                socket.receive(goi);
                return Arrays.copyOf(goi.getData(), goi.getLength());
            }
            @Override public void close() { socket.close(); }
        }

        /** Ma cuoc goi da gui 1 lan luc ket noi; sau do moi goi = 2 byte do dai + goi. Luong tieng va luong hinh cung gui nen can synchronized. */
        private record DuongTcp(Socket socket) implements Duong {
            @Override public synchronized void gui(byte[] goi) throws IOException {
                socket.getOutputStream().write(ByteBuffer.allocate(2 + goi.length).putShort((short) goi.length).put(goi).array());
            }
            @Override public byte[] nhan() throws IOException {
                DataInputStream vao = new DataInputStream(socket.getInputStream());
                byte[] goi = new byte[vao.readUnsignedShort()];
                vao.readFully(goi);
                return goi;
            }
            @Override public void close() throws IOException { socket.close(); }
        }
    }

    /**
     * [FR18] Lay hinh tu webcam. Java khong co san lenh doc webcam nen nho chuong trinh ffmpeg:
     * ffmpeg mo camera roi in lien tiep cac anh JPEG ra stdout, lop nay cat thanh tung anh.
     */
    public static class Camera implements Closeable {
        private volatile Process ffmpeg;
        private volatile boolean daDong;

        /** khiCoAnh nhan tung anh JPEG 320 x 240, 10 anh/giay. Ca 2 ham deu duoc goi tren luong nen. */
        public Camera(Consumer<byte[]> khiCoAnh, Consumer<String> khiLoi) {
            new Thread(() -> {
                try {
                    List<String> lenh = new ArrayList<>(List.of("ffmpeg", "-loglevel", "error"));
                    lenh.addAll(nguon());
                    lenh.addAll(List.of("-vf", "scale=320:240", "-r", "10", "-q:v", "8", "-f", "mjpeg", "-"));
                    ffmpeg = new ProcessBuilder(lenh).redirectError(ProcessBuilder.Redirect.DISCARD).start();
                    if (daDong) ffmpeg.destroy();                          // vua tat trong luc dang mo
                    catAnh(ffmpeg.getInputStream(), khiCoAnh);
                    if (!daDong) khiLoi.accept("Không mở được camera (chưa cắm, hoặc ứng dụng khác đang dùng)");
                } catch (IOException e) {
                    if (!daDong) khiLoi.accept("Muốn bật camera thì cài ffmpeg trước (xem README mục 1.2)");
                }
            }, "camera").start();
        }

        /** Linux: camera la file /dev/video0. Windows: phai goi dung ten, nen hoi ffmpeg ten camera dau tien. */
        private static List<String> nguon() throws IOException {
            if (!System.getProperty("os.name").startsWith("Windows")) return List.of("-f", "v4l2", "-i", "/dev/video0");
            Process p = new ProcessBuilder("ffmpeg", "-hide_banner", "-list_devices", "true", "-f", "dshow", "-i", "dummy")
                    .redirectErrorStream(true).start();
            Matcher ten = Pattern.compile("\"([^\"]+)\"").matcher(new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8));
            return List.of("-f", "dshow", "-i", "video=" + (ten.find() ? ten.group(1) : ""));
        }

        /** Moi anh JPEG ket thuc bang 2 byte FF D9. */
        private static void catAnh(InputStream in, Consumer<byte[]> khiCoAnh) {
            ByteArrayOutputStream anh = new ByteArrayOutputStream();
            try (InputStream vao = new BufferedInputStream(in)) {
                for (int truoc = 0, b; (b = vao.read()) >= 0; truoc = b) {
                    anh.write(b);
                    if (truoc != 0xFF || b != 0xD9) continue;
                    khiCoAnh.accept(anh.toByteArray());
                    anh.reset();
                }
            } catch (IOException e) { /* da tat camera */ }
        }

        @Override public void close() {
            daDong = true;
            if (ffmpeg != null) ffmpeg.destroy();
        }
    }
}
