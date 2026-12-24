// GOI VIDEO: lay anh JPEG tu webcam bang chuong trinh ffmpeg
package mailclient.giaothuc.goi_udp;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Consumer;
import java.util.regex.*;

/**
 * [FR18] Lay hinh tu webcam. Java khong co san lenh doc webcam nen nho chuong trinh ffmpeg:
 * ffmpeg mo camera roi in lien tiep cac anh JPEG ra stdout, lop nay cat thanh tung anh.
 */
public class Camera implements Closeable {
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
