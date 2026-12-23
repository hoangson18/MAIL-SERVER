package mailserver.chat;

import mailserver.*;

/** Server chat: moi client 1 ChatSession giu ket noi lau dai, xem TcpServer. */
public class ChatServer extends TcpServer {
    public ChatServer(UserStore users) {
        super("CHAT", Config.CONG_CHAT, socket -> new ChatSession(socket, users), "ERR Server qua tai, thu lai sau");
    }
}
