// GUI THU (server). Giao thuc: SMTP, mo TCP cong 2525
package mailserver.giaothuc.guithu_smtp;

import mailserver.Config;
import mailserver.csdl.UserStore;
import mailserver.giaothuc.ketnoi_tcp.TcpServer;

/** Server SMTP (gui thu): moi client 1 SmtpSession, xem TcpServer. */
public class SmtpServer extends TcpServer {
    public SmtpServer(UserStore users) {
        super("SMTP", Config.CONG_SMTP, socket -> new SmtpSession(socket, users), "421 Server qua tai, thu lai sau");
    }
}
