package mailclient;

import java.nio.file.Path;

/** Cong dich vu (phai trung voi server, doi bang tham so JVM vd -Dsmtp.port=25) va cac gioi han. */
public final class Config {
    private Config() {}

    public static final int CONG_SMTP = Integer.getInteger("smtp.port", 2525);
    public static final int CONG_POP3 = Integer.getInteger("pop3.port", 1100);
    public static final int CONG_CHAT = Integer.getInteger("chat.port", 5000);
    public static final int CONG_UDP  = Integer.getInteger("udp.port", 5001);
    public static final int CONG_INTERNET = Integer.getInteger("internet.port", 443);      // khi nhap ten mien, xem net/Internet

    /** Dia chi may chu dien san, dat bang -Dmaychu=... (goi CHO_MAY_KIA.zip). null = dung dia chi dang nhap gan nhat. */
    public static final String MAY_CHU_DIEN_SAN = System.getProperty("maychu");

    public static final int CHO_KET_NOI_MS = 5_000;
    public static final int CHO_TRA_LOI_MS = 10_000;
    public static final int CHO_LUU_THU_MS = 120_000;         // server can thoi gian luu tep lon vao CSDL

    public static final int TEP_THU_TOI_DA  = 10_000_000;     // byte: tong tep dinh kem cua 1 thu
    public static final int TEP_CHAT_TOI_DA = 500 * 1024;     // byte: 1 tep gui qua chat

    /** Noi client ghi nho: thu da doc, may chu dung gan nhat, dau van tay chung chi TLS. */
    public static final Path THU_MUC = Path.of(System.getProperty("user.home"), ".mailclient");
}
