package mailclient;

import java.nio.file.Path;

/** Cong dich vu (phai trung voi server, doi bang tham so JVM vd -Dsmtp.port=25) va cac gioi han. */
public final class Config {
    private Config() {}

    /**
     * Che do tu test tren 1 may, dat bang -Dtest=<ten dang nhap dien san>. null = chay binh thuong.
     * Cong va cho ghi nho deu khac binh thuong, nen khong noi nham vao server that (tru khi tu go ten mien cua no).
     */
    public static final String TEST = System.getProperty("test");

    public static final int CONG_SMTP = cong("smtp.port", 2525);
    public static final int CONG_POP3 = cong("pop3.port", 1100);
    public static final int CONG_CHAT = cong("chat.port", 5000);
    public static final int CONG_UDP  = cong("udp.port", 5001);
    public static final int CONG_INTERNET = Integer.getInteger("internet.port", 443);      // khi nhap ten mien, xem giaothuc/Internet

    /** Dia chi may chu dien san, dat bang -Dmaychu=... (goi CHO_MAY_KIA.zip). null = dung dia chi dang nhap gan nhat. */
    public static final String MAY_CHU_DIEN_SAN = System.getProperty("maychu", TEST == null ? null : "127.0.0.1");

    public static final int CHO_KET_NOI_MS = 5_000;
    public static final int CHO_TRA_LOI_MS = 10_000;
    public static final int CHO_LUU_THU_MS = 120_000;         // server can thoi gian luu tep lon vao CSDL

    public static final int TEP_THU_TOI_DA  = 10_000_000;     // byte: tong tep dinh kem cua 1 thu
    public static final int TEP_CHAT_TOI_DA = 500 * 1024;     // byte: 1 tep gui qua chat

    /** Noi client ghi nho: thu da doc, may chu dung gan nhat, dau van tay chung chi TLS. */
    public static final Path THU_MUC = Path.of(System.getProperty("user.home"), TEST == null ? ".mailclient" : ".mailclient-test");

    private static int cong(String khoa, int macDinh) {
        return Integer.getInteger(khoa, TEST == null ? macDinh : macDinh + 10_000);
    }
}
