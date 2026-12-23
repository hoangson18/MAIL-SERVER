package mailclient.model;

import java.util.Base64;

/**
 * 1 tin nhan chat. loai: MSG = tin thuong; NEW / ADD / LEAVE = su kien cua nhom.
 * Tep gui qua chat cung la 1 tin MSG, noi dung co dang "FILE:<ten>:<base64>".
 */
public record ChatMessage(String tu, long luc, String loai, String noiDung) {

    public boolean laSuKien() { return !loai.equals("MSG"); }
    public boolean laTep()    { return noiDung.startsWith("FILE:") && noiDung.indexOf(':', 5) > 0; }
    public String tenTep()    { return noiDung.substring(5, noiDung.indexOf(':', 5)); }
    public byte[] duLieuTep() { return Base64.getDecoder().decode(noiDung.substring(noiDung.indexOf(':', 5) + 1)); }

    public static String dongGoiTep(String ten, byte[] duLieu) {
        return "FILE:" + ten + ":" + Base64.getEncoder().encodeToString(duLieu);
    }

    /** Chu ngan gon de hien trong thong bao noi. */
    public String tomTat() { return laTep() ? "đã gửi tệp " + tenTep() : noiDung; }
}
