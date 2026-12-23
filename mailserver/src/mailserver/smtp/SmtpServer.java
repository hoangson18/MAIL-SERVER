package mailserver.smtp;

import mailserver.*;

/** Server SMTP (gui thu): moi client 1 SmtpSession, xem TcpServer. */
public class SmtpServer extends TcpServer {
    public SmtpServer(UserStore users) {
        super("SMTP", Config.CONG_SMTP, socket -> new SmtpSession(socket, users), "421 Server qua tai, thu lai sau");
    }
}
