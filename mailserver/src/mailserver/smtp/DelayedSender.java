package mailserver.smtp;

import java.util.Set;

import mailserver.*;
import mailserver.MailStore.Mail;
import mailserver.chat.ChatHub;

/** [FR20] Thread gui thu hen gio: cu 5 giay tim cac thu da den gio trong hop SCHEDULED va giao cho nguoi nhan. */
public class DelayedSender implements Runnable {
    @Override
    public void run() {
        while (true) {
            try {
                Thread.sleep(5000);
                for (Mail m : MailStore.thuDenHen()) gui(m);
            } catch (DbException e) {
                System.err.println("[HEN GIO] Loi CSDL: " + e.getMessage());
            } catch (InterruptedException e) {
                return;                                     // server dang tat
            }
        }
    }

    private void gui(Mail m) {
        Set<String> nguoiNhan = Mime.tachDiaChi(m.nguoiNhan + "," + m.cc + "," + m.bcc);
        if (!MailStore.giaoThuHen(m, nguoiNhan)) return;    // nguoi dung vua huy hen
        System.out.println("[HEN GIO] Da gui thu #" + m.id + " cua " + m.nguoiGui + " -> " + nguoiNhan);
        for (String ten : nguoiNhan) ChatHub.baoThuMoi(ten, m.nguoiGui, m.tieuDe);
        ChatHub.sendTo(UserStore.chuanHoa(m.nguoiGui), "MAILSENT " + m.tieuDe);
    }
}
