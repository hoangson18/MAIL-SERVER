// NHAN THU, DANG NHAP (server). Giao thuc: POP3, mo TCP cong 1100
package mailserver.giaothuc.nhanthu_pop3;

import mailserver.Config;
import mailserver.csdl.UserStore;
import mailserver.giaothuc.ketnoi_tcp.TcpServer;

/** Server POP3 (nhan thu): moi client 1 Pop3Session, xem TcpServer. */
public class Pop3Server extends TcpServer {
    public Pop3Server(UserStore users) {
        super("POP3", Config.CONG_POP3, socket -> new Pop3Session(socket, users), "-ERR Server qua tai, thu lai sau");
    }
}
