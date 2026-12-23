package mailclient.model;

/** Tai khoan dang dung: du thong tin de cac lop trong goi net ket noi toi server. */
public record Account(String mayChu, String ten, String matKhau, boolean tls) {}
