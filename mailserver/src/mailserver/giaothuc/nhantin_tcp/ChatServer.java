// NHAN TIN (server). Giao thuc: tu thiet ke, mo TCP cong 5000
package mailserver.giaothuc.nhantin_tcp;

import mailserver.Config;
import mailserver.csdl.UserStore;
import mailserver.giaothuc.ketnoi_tcp.TcpServer;

/** Server chat: moi client 1 ChatSession giu ket noi lau dai, xem TcpServer. */
public class ChatServer extends TcpServer {
    public ChatServer(UserStore users) {
        super("CHAT", Config.CONG_CHAT, socket -> new ChatSession(socket, users), "ERR Server qua tai, thu lai sau");
    }
}
