package mailserver;

import java.util.List;

import mailserver.csdl.CsdlTest;
import mailserver.csdl.Database;
import mailserver.csdl.DbException;
import mailserver.csdl.UserStore;
import mailserver.giaothuc.baomat_tls.Tls;
import mailserver.giaothuc.guithu_smtp.DelayedSender;
import mailserver.giaothuc.guithu_smtp.SmtpServer;
import mailserver.giaothuc.khacmang_internet.CongInternet;
import mailserver.giaothuc.nhanthu_pop3.Pop3Server;
import mailserver.giaothuc.nhantin_tcp.ChatServer;
import mailserver.giaothuc.timmaychu_udp.UdpServer;

/** Diem khoi dong server: tao CSDL -> nap tai khoan -> chay moi dich vu tren 1 thread rieng. */
public class MailServer {
    public static void main(String[] args) throws InterruptedException {
        try {
            Database.init();
            UserStore users = new UserStore();
            if (Config.TEST) CsdlTest.taoTaiKhoan(users);
            else users.importLegacyIfEmpty("users.txt");
            users.ensureDefaultMailboxes();
            Tls.khoiDong();

            List<Thread> dichVu = List.of(
                    new Thread(new SmtpServer(users), "SMTP-Server"),
                    new Thread(new Pop3Server(users), "POP3-Server"),
                    new Thread(new ChatServer(users), "CHAT-Server"),
                    new Thread(new UdpServer(), "UDP-Server"),
                    new Thread(new CongInternet(users), "INTERNET-Server"),
                    new Thread(new DelayedSender(), "Hen-gio-gui"));
            for (Thread t : dichVu) t.start();

            System.out.println("=== Mail Server dang chay ===");
            System.out.println("SMTP: " + Config.CONG_SMTP + " | POP3: " + Config.CONG_POP3
                    + " | CHAT: " + Config.CONG_CHAT + " | UDP: " + Config.CONG_UDP + " | INTERNET: " + Config.CONG_INTERNET);
            if (!Config.TEN_MIEN_INTERNET.isEmpty()) System.out.println("Client o mang khac nhap dia chi: " + Config.TEN_MIEN_INTERNET);
            if (Config.TEST) System.out.println("CHE DO TEST: chi dung trong may nay. Tai khoan an, binh, cuong, mat khau 1234");
            System.out.println("Nhan Ctrl+C de dung server.");
            for (Thread t : dichVu) t.join();
        } catch (DbException e) {
            System.err.println("Khong the khoi dong server: " + e.getMessage());
            System.exit(1);
        }
    }
}
