package mailclient.model;

import java.util.*;

/** Thu dang soan. uidNhap = id thu nhap dang sua tren server (null = thu moi). */
public record Draft(String den, String cc, String bcc, String tieuDe, String noiDung, List<Attachment> tep, String uidNhap) {

    /** "ban, quoc;lan" -> [ban, quoc, lan]: ngan cach bang dau phay, cham phay hoac khoang trang, bo ten trung. */
    public static Set<String> tach(String danhSach) {
        Set<String> kq = new LinkedHashSet<>(List.of(danhSach.split("[,;\\s]+")));
        kq.remove("");
        return kq;
    }

    /** Tat ca nguoi nhan: Den + Cc + Bcc. */
    public Set<String> nguoiNhan() { return tach(den + "," + cc + "," + bcc); }

    public boolean trong() {
        return nguoiNhan().isEmpty() && tieuDe.isBlank() && noiDung.isBlank() && tep.isEmpty();
    }

    public long tongTep() { return tep.stream().mapToLong(t -> t.duLieu().length).sum(); }
}
