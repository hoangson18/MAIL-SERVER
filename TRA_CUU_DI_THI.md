# Tra cứu nhanh khi đi thi

> Mở file này trong VS Code rồi bấm `Ctrl+Shift+V` (xem trước): **bấm vào tên hàm là nhảy tới đúng dòng code**.

## 1. Tìm code trong 5 giây

| Muốn | Cách làm trong VS Code |
|---|---|
| Chạy app | `Ctrl+Shift+D`, chọn **1. MailServer** rồi bấm ▷, chờ `=== Mail Server dang chay ===`; sau đó chọn **2. MailClient** rồi bấm ▷, bấm mấy lần thì có bấy nhiêu cửa sổ (**3. Mở 5 MailClient** mở 5 cái cùng lúc) |
| Tự test, máy không có SQL Server | Chọn **4. Tự test trên 1 máy** rồi bấm ▷: server test và 3 client `an`, `binh`, `cuong` tự mở, chỉ việc bấm **Đăng nhập**. Dữ liệu và cổng riêng, không đụng tới server chính |
| Tìm theo chức năng | `Ctrl+Shift+F`, gõ mã chức năng, ví dụ `[FR12]`: hiện mọi chỗ liên quan ở cả client lẫn server (bảng mã ở mục 3) |
| Tìm theo tiếng Việt | `Ctrl+Shift+F`, gõ **không dấu**: `gui thu`, `dang ky`, `khoa hop thu`. Chú thích trong code đều viết không dấu |
| Mở file | `Ctrl+P`, gõ tên file, ví dụ `smtp`, `pop3`, `udp`, `cuocgoi` |
| Mở 1 lớp, ví dụ `SmtpSession` | `Ctrl+T`, gõ tên lớp (chờ góc dưới hiện **Java: Ready**) |
| Xem mọi hàm trong 1 file | `Ctrl+Shift+O` |
| Tới chỗ viết hàm / xem ai gọi hàm | `F12` / `Shift+F12` |

Đầu mỗi file có tóm tắt; trong mỗi lớp, các phần ngăn nhau bằng dòng `// ===== ten phan =====`.

## 2. Bản đồ code: mỗi giao thức 1 file

Phần cần giải thích nằm trong thư mục **`giaothuc/`** của cả server lẫn client, **tên file giống nhau ở hai bên**. Bấm `Ctrl+P` gõ `smtp` là hiện cả hai. Đầu mỗi file có vài dòng tóm tắt để đọc cho thầy nghe.

| Thầy hỏi về | Server `giaothuc/` | Client `giaothuc/` |
|---|---|---|
| Socket TCP, đa luồng | [Tcp](mailserver/src/mailserver/giaothuc/Tcp.java) (TcpServer, Session) | [Tcp](mailclient/src/mailclient/giaothuc/Tcp.java) (Conn) |
| **SMTP**: gửi thư, hẹn giờ gửi | [Smtp](mailserver/src/mailserver/giaothuc/Smtp.java) (SmtpSession, DelayedSender) | [Smtp](mailclient/src/mailclient/giaothuc/Smtp.java) (SmtpClient, MimeBuilder) |
| **POP3**: nhận thư, đăng ký, đăng nhập | [Pop3](mailserver/src/mailserver/giaothuc/Pop3.java) (Pop3Session) | [Pop3](mailclient/src/mailclient/giaothuc/Pop3.java) (Pop3Client) |
| **Nhắn tin**: riêng, chung, nhóm | [Chat](mailserver/src/mailserver/giaothuc/Chat.java) (ChatSession, ChatHub) | [Chat](mailclient/src/mailclient/giaothuc/Chat.java) (ChatClient) |
| **Gọi thoại, gọi video** | [CuocGoi](mailserver/src/mailserver/giaothuc/CuocGoi.java) (CallHub, VoiceSession) | [CuocGoi](mailclient/src/mailclient/giaothuc/CuocGoi.java) (VoiceClient, Camera) |
| **UDP**: tìm máy chủ; server chuyển tiếng và hình cuộc gọi | [Udp](mailserver/src/mailserver/giaothuc/Udp.java) (UdpServer) | [Udp](mailclient/src/mailclient/giaothuc/Udp.java) (ServerFinder) |
| **TLS**: mã hóa | [Tls](mailserver/src/mailserver/giaothuc/Tls.java) (Tls) | [Tls](mailclient/src/mailclient/giaothuc/Tls.java) (TlsClient) |
| Khác mạng, qua Internet | [Internet](mailserver/src/mailserver/giaothuc/Internet.java) (CongInternet) | [Internet](mailclient/src/mailclient/giaothuc/Internet.java) (Internet) |
| CSDL, SQL | [CoSoDuLieu](mailserver/src/mailserver/CoSoDuLieu.java): [kết nối](mailserver/src/mailserver/CoSoDuLieu.java#L31), [tài khoản](mailserver/src/mailserver/CoSoDuLieu.java#L329), [thư](mailserver/src/mailserver/CoSoDuLieu.java#L451), [tin nhắn, nhóm](mailserver/src/mailserver/CoSoDuLieu.java#L776) | (client không dùng SQL) |

```
mailserver/src/mailserver/
  MailServer     main: tạo CSDL rồi chạy 6 thread (SMTP, POP3, CHAT, UDP, Internet, hẹn giờ gửi)
  giaothuc/      ★ Tcp, Smtp, Pop3, Chat, CuocGoi, Udp, Tls, Internet
  CoSoDuLieu     toàn bộ SQL
  Config         cổng, SQL Server, các giới hạn

mailclient/src/mailclient/
  MailClient     main
  giaothuc/      ★ Tcp, Smtp, Pop3, Chat, CuocGoi, Udp, Tls, Internet
  ui/            chỉ có giao diện
    MainFrame    cửa sổ chính, đăng nhập / đăng xuất, chạy việc nền
    AuthPanel    màn hình đăng nhập, đăng ký
    ManThu       màn hình Thư: MailController (bấm nút thì làm gì), MailPanel, MailRow, MailReader, ComposePopup
    ManChat      màn hình Chat, Nhóm, Gọi: ChatController (bấm nút thì làm gì), ChatPanel, ChatBubble, GroupDialog, CallDialog
    DoDungChung  màu, hình, nút bấm, thanh bên trái, thông báo
  DuLieu         kiểu dữ liệu: Account, Mail, Draft, Attachment, ChatMessage, ReadState
  Config         cổng, thời gian chờ, giới hạn

mailserver/mo-internet.bat    đưa cổng 5002 ra Internet (chạy 1 lần trên máy server)
dong-goi-client.bat           tạo CHO_MAY_KIA.zip để chép sang máy Windows hoặc Linux khác
```

**Thầy hỏi "sao vài lớp nằm chung 1 file?"** Các lớp cùng một giao thức là lớp lồng tĩnh (`static class`) trong một lớp bao ngoài, gom theo chủ đề cho dễ đọc. Mỗi lớp vẫn làm một việc riêng.

## 3. Chức năng → code ở đâu

| Mã | Chức năng | Client | Server | Lệnh mạng |
|---|---|---|---|---|
| FR01 | Đăng ký | [AuthPanel.gui](mailclient/src/mailclient/ui/AuthPanel.java#L86) → [Pop3Client.dangKy](mailclient/src/mailclient/giaothuc/Pop3.java#L121) | [Pop3Session.truocDangNhap](mailserver/src/mailserver/giaothuc/Pop3.java#L82) → [UserStore.register](mailserver/src/mailserver/CoSoDuLieu.java#L368) | `REG` |
| FR02 | Đăng nhập | [MainFrame.dangNhap](mailclient/src/mailclient/ui/MainFrame.java#L113) → [Pop3Client.dangNhap](mailclient/src/mailclient/giaothuc/Pop3.java#L27) | [Pop3Session.pass](mailserver/src/mailserver/giaothuc/Pop3.java#L102) → [UserStore.authenticate](mailserver/src/mailserver/CoSoDuLieu.java#L359) | `USER`, `PASS` |
| FR03 | Soạn, gửi thư | [ComposePopup.gui](mailclient/src/mailclient/ui/ManThu.java#L779) → [MailController.gui](mailclient/src/mailclient/ui/ManThu.java#L155) → [SmtpClient.guiThu](mailclient/src/mailclient/giaothuc/Smtp.java#L28) | [SmtpSession.data](mailserver/src/mailserver/giaothuc/Smtp.java#L132) → [MailStore.guiThu](mailserver/src/mailserver/CoSoDuLieu.java#L515) | `EHLO` … `DATA` |
| FR04 | Cc/Bcc, liên kết, chữ ký, emoji, thư nháp | [ComposePopup.thanhCongCu](mailclient/src/mailclient/ui/ManThu.java#L693), [QuickMenu.emoji](mailclient/src/mailclient/ui/DoDungChung.java#L885), [SmtpClient.luuNhap](mailclient/src/mailclient/giaothuc/Smtp.java#L42) | [SmtpSession.save](mailserver/src/mailserver/giaothuc/Smtp.java#L154) → [MailStore.luuNhap](mailserver/src/mailserver/CoSoDuLieu.java#L529) | `SAVE` |
| FR05 | Hộp thư đến, thư chưa đọc | [Pop3Client.taiThu](mailclient/src/mailclient/giaothuc/Pop3.java#L57) → [MailPanel.hienThu](mailclient/src/mailclient/ui/ManThu.java#L298), [ReadState](mailclient/src/mailclient/DuLieu.java#L183) | [Pop3Session.trongHopThu](mailserver/src/mailserver/giaothuc/Pop3.java#L117) → [MailStore.list](mailserver/src/mailserver/CoSoDuLieu.java#L554) | `LIST`, `UIDL`, `RETR` |
| FR06 | Hộp thư đã gửi | [MailPanel.ThuMuc](mailclient/src/mailclient/ui/ManThu.java#L211) | [MailStore.deliverSentCopy](mailserver/src/mailserver/CoSoDuLieu.java#L526) | |
| FR07 | Đọc, trả lời, xóa thư | [MailReader.hien](mailclient/src/mailclient/ui/ManThu.java#L560), [MailController.traLoi](mailclient/src/mailclient/ui/ManThu.java#L121), [MailController.xoaHan](mailclient/src/mailclient/ui/ManThu.java#L90) | [Pop3Session.quit](mailserver/src/mailserver/giaothuc/Pop3.java#L200) → [MailStore.delete](mailserver/src/mailserver/CoSoDuLieu.java#L635) | `DELE`, `QUIT` |
| FR08 | Tìm thư (không cần gõ dấu) | [MailPanel.loc](mailclient/src/mailclient/ui/ManThu.java#L347) → [Mail.khop](mailclient/src/mailclient/DuLieu.java#L127) | | |
| FR09 | Báo thư mới tức thì | [ChatController.xuLy](mailclient/src/mailclient/ui/ManChat.java#L157) | [ChatHub.baoThuMoi](mailserver/src/mailserver/giaothuc/Chat.java#L234) | `NEWMAIL` |
| FR10 | Chat riêng, chat chung | gửi [ChatController.guiTin](mailclient/src/mailclient/ui/ManChat.java#L222), nhận [ChatController.nhanTin](mailclient/src/mailclient/ui/ManChat.java#L141) | [ChatSession.tinRieng](mailserver/src/mailserver/giaothuc/Chat.java#L107), [ChatSession.tinChung](mailserver/src/mailserver/giaothuc/Chat.java#L115) → [ChatStore.luu](mailserver/src/mailserver/CoSoDuLieu.java#L793) | `MSG`, `ALL`, `HISTORY` |
| FR11 | Nhóm chat | [ChatController.taoNhom](mailclient/src/mailclient/ui/ManChat.java#L251), [ChatController.themNguoi](mailclient/src/mailclient/ui/ManChat.java#L257), [ChatController.roiNhom](mailclient/src/mailclient/ui/ManChat.java#L266) | [ChatSession.taoNhom](mailserver/src/mailserver/giaothuc/Chat.java#L128), [ChatSession.tinNhom](mailserver/src/mailserver/giaothuc/Chat.java#L150) → [GroupStore.tao](mailserver/src/mailserver/CoSoDuLieu.java#L889) | `GCREATE`, `GADD`, `GLEAVE`, `GMSG` |
| FR12 | Tệp đính kèm | gửi [MimeBuilder.build](mailclient/src/mailclient/giaothuc/Smtp.java#L90), tải [Pop3Client.taiTep](mailclient/src/mailclient/giaothuc/Pop3.java#L92), qua chat [ChatController.guiTep](mailclient/src/mailclient/ui/ManChat.java#L228) | [Mime.phanTich](mailserver/src/mailserver/CoSoDuLieu.java#L680), [Pop3Session.attach](mailserver/src/mailserver/giaothuc/Pop3.java#L189) | MIME base64, `ATTACH` |
| FR13 | Chặn gửi ra ngoài domain | báo lỗi ở [SmtpClient.guiThu](mailclient/src/mailclient/giaothuc/Smtp.java#L28) | [SmtpSession.rcpt](mailserver/src/mailserver/giaothuc/Smtp.java#L120) | mã `550` |
| FR14 | Quên mật khẩu | [AuthPanel.quenMatKhau](mailclient/src/mailclient/ui/AuthPanel.java#L94) → [Pop3Client.quenMatKhau](mailclient/src/mailclient/giaothuc/Pop3.java#L124) | [UserStore.datLaiMatKhau](mailserver/src/mailserver/CoSoDuLieu.java#L386) | `FORGOT` |
| FR15 | Đổi mật khẩu | [MainFrame.doiMatKhau](mailclient/src/mailclient/ui/MainFrame.java#L155) → [Pop3Client.doiMatKhau](mailclient/src/mailclient/giaothuc/Pop3.java#L127) | [UserStore.doiMatKhau](mailserver/src/mailserver/CoSoDuLieu.java#L397) | `CHPASS` |
| FR16 | Dấu sao, tạm ẩn, thùng rác | [MailController.ganSao](mailclient/src/mailclient/ui/ManThu.java#L99), [MailController.tamAn](mailclient/src/mailclient/ui/ManThu.java#L93), [MailController.vaoThungRac](mailclient/src/mailclient/ui/ManThu.java#L83) | [MailStore.ganSao](mailserver/src/mailserver/CoSoDuLieu.java#L596), [MailStore.tamAn](mailserver/src/mailserver/CoSoDuLieu.java#L601), [MailStore.chuyen](mailserver/src/mailserver/CoSoDuLieu.java#L609), [MailStore.khoiPhuc](mailserver/src/mailserver/CoSoDuLieu.java#L620) | `XSTAR`, `XSNOOZE`, `XMOVE`, `XRESTORE` |
| **FR17** | **Tìm máy chủ trong LAN** | [AuthPanel.timMayChu](mailclient/src/mailclient/ui/AuthPanel.java#L101) → [ServerFinder.tim](mailclient/src/mailclient/giaothuc/Udp.java#L22) | [UdpServer.run](mailserver/src/mailserver/giaothuc/Udp.java#L28) | UDP `QSMAIL?` |
| **FR18** | **Gọi thoại, gọi video trong nhóm** | [ChatController.goi](mailclient/src/mailclient/ui/ManChat.java#L297), [CallDialog](mailclient/src/mailclient/ui/ManChat.java#L692), [VoiceClient](mailclient/src/mailclient/giaothuc/CuocGoi.java#L32), [Camera](mailclient/src/mailclient/giaothuc/CuocGoi.java#L216) | [CallHub](mailserver/src/mailserver/giaothuc/CuocGoi.java#L31), [UdpServer.chuyenCuocGoi](mailserver/src/mailserver/giaothuc/Udp.java#L54) | `CALL`, `ACCEPT`, `HANGUP`, `CALLWHO` + UDP (qua Internet: `VOICE`) |
| **FR19** | **Mã hóa TLS** | [Conn.batTls](mailclient/src/mailclient/giaothuc/Tcp.java#L53) → [TlsClient](mailclient/src/mailclient/giaothuc/Tls.java#L23) | [Session.batTls](mailserver/src/mailserver/giaothuc/Tcp.java#L155) → [Tls.boc](mailserver/src/mailserver/giaothuc/Tls.java#L40) | `STARTTLS`, `STLS` |
| **FR20** | **Hẹn giờ gửi** | [ComposePopup.menuHenGio](mailclient/src/mailclient/ui/ManThu.java#L808) → [SmtpClient.guiThu](mailclient/src/mailclient/giaothuc/Smtp.java#L28) | [SmtpSession.mail](mailserver/src/mailserver/giaothuc/Smtp.java#L105), [MailStore.henGio](mailserver/src/mailserver/CoSoDuLieu.java#L537), [DelayedSender](mailserver/src/mailserver/giaothuc/Smtp.java#L220) | `HOLDUNTIL=` |
| **FR21** | **Chỉ tải thư mới (không tải lại hết)** | [Pop3Client.taiThu](mailclient/src/mailclient/giaothuc/Pop3.java#L57) | [Pop3Session.xstate](mailserver/src/mailserver/giaothuc/Pop3.java#L178) | `XSTATE` |
| **FR22** | **Trả lời tất cả, chuyển tiếp** | [MailController.traLoi](mailclient/src/mailclient/ui/ManThu.java#L121), [MailController.chuyenTiep](mailclient/src/mailclient/ui/ManThu.java#L132) | | |
| **FR23** | **Đánh dấu chưa đọc / đọc hết** | [MailPanel.danhDau](mailclient/src/mailclient/ui/ManThu.java#L363), [MailPanel.docHet](mailclient/src/mailclient/ui/ManThu.java#L368) | | |
| **FR24** | **Nhớ máy chủ + tên, tự nối lại chat** | [AuthPanel.nho](mailclient/src/mailclient/ui/AuthPanel.java#L146), [ChatController.matKetNoi](mailclient/src/mailclient/ui/ManChat.java#L108) | | |
| **FR25** | **Kết nối khi hai máy khác mạng (qua Internet)** | [Internet.noi](mailclient/src/mailclient/giaothuc/Internet.java#L28) | [CongInternet.phucVu](mailserver/src/mailserver/giaothuc/Internet.java#L40), [VoiceSession](mailserver/src/mailserver/giaothuc/CuocGoi.java#L118) | dòng đầu: `SMTP`, `POP3`, `CHAT`, `VOICE ma` |

Chữ đậm = chức năng mới thêm, chưa có trong báo cáo.

## 4. Thầy hỏi "chỗ nào…", trả lời và mở ngay

| Câu hỏi | Trả lời ngắn | Mở |
|---|---|---|
| Server mở cổng, nhận client ở đâu? | `ServerSocket.bind()` rồi lặp `accept()`; SMTP, POP3, CHAT dùng chung 1 lớp | [TcpServer.run](mailserver/src/mailserver/giaothuc/Tcp.java#L49) |
| Nhiều client cùng lúc thì sao? | Mỗi client 1 thread lấy từ `ThreadPoolExecutor`, tối đa 200 | [TcpServer (hàm tạo)](mailserver/src/mailserver/giaothuc/Tcp.java#L40) |
| Quá tải thì sao? | Trả lời câu "bận" đúng giao thức rồi đóng, server không treo | [TcpServer.reject](mailserver/src/mailserver/giaothuc/Tcp.java#L70) |
| 1 phiên làm việc chạy thế nào? | Đọc 1 dòng, tách `LENH tham so`, gọi `xuLy()`, gửi trả lời; hết phiên thì `finally` dọn dẹp | [Session.run](mailserver/src/mailserver/giaothuc/Tcp.java#L120) |
| Client gửi, nhận qua socket ở đâu? | Mỗi lệnh 1 dòng UTF-8, kết thúc `\r\n` | [Conn.gui](mailclient/src/mailclient/giaothuc/Tcp.java#L61), [Conn.doc](mailclient/src/mailclient/giaothuc/Tcp.java#L77) |
| Chống treo khi mạng chậm? | Client: chờ kết nối 5 giây, chờ trả lời 10 giây; server: im lặng 5 phút thì ngắt | [Config (client)](mailclient/src/mailclient/Config.java#L24), [Config (server)](mailserver/src/mailserver/Config.java#L46) |
| Vì sao giao diện không bị đơ? | Gọi mạng ở luồng nền bằng `SwingWorker`, xong mới cập nhật giao diện | [MainFrame.chayNen](mailclient/src/mailclient/ui/MainFrame.java#L69) |
| Đồng bộ giữa các thread ở đâu? | `synchronized gui()` vì thread khác cũng gửi vào phiên này; danh sách online là `ConcurrentHashMap` | [Session.gui](mailserver/src/mailserver/giaothuc/Tcp.java#L164), [ChatHub](mailserver/src/mailserver/giaothuc/Chat.java#L195) |
| UDP dùng ở đâu, vì sao? | Tìm máy chủ (cần broadcast) và tiếng, hình cuộc gọi (cần nhanh, mất vài gói không sao). Thư, tin nhắn dùng TCP vì không được mất. Client ở mạng khác thì tiếng nói cũng đi bằng TCP | [UdpServer.run](mailserver/src/mailserver/giaothuc/Udp.java#L28), [VoiceClient](mailclient/src/mailclient/giaothuc/CuocGoi.java#L32) |
| Broadcast ở đâu? | `setBroadcast(true)`, gửi tới địa chỉ broadcast của từng card mạng | [ServerFinder.tim](mailclient/src/mailclient/giaothuc/Udp.java#L22) |
| Dòng chỉ có dấu `.` trong nội dung thư? | Dot-stuffing: gửi thêm 1 dấu chấm, bên nhận bỏ đi | [Conn.guiNhieuDong](mailclient/src/mailclient/giaothuc/Tcp.java#L69), [SmtpSession.nhanThu](mailserver/src/mailserver/giaothuc/Smtp.java#L168), [Session.guiNhieuDong](mailserver/src/mailserver/giaothuc/Tcp.java#L171), [Conn.hoiNhieuDong](mailclient/src/mailclient/giaothuc/Tcp.java#L97) |
| 3 trạng thái của POP3? | AUTHORIZATION → TRANSACTION → UPDATE | [Pop3Session.xuLy](mailserver/src/mailserver/giaothuc/Pop3.java#L58) |
| `DELE` xong sao thư vẫn còn? | Mới chỉ đánh dấu, `QUIT` đúng cách mới xóa thật; rớt mạng thì thư không mất | [Pop3Session.quit](mailserver/src/mailserver/giaothuc/Pop3.java#L200) |
| 2 máy mở cùng 1 hộp thư? | Hộp thư bị khóa bằng tập `LOCKED`, máy sau nhận `[IN-USE]` và tự thử lại tối đa 10 giây | [Pop3Session.pass](mailserver/src/mailserver/giaothuc/Pop3.java#L102), [Pop3Client.dangNhap](mailclient/src/mailclient/giaothuc/Pop3.java#L27) |
| Mật khẩu lưu thế nào? | PBKDF2-HMAC-SHA256, 10.000 vòng, salt riêng từng người; không lưu mật khẩu thô | [UserStore.bam](mailserver/src/mailserver/CoSoDuLieu.java#L377) |
| Chống SQL injection? | Tham số luôn đi qua dấu `?` của `PreparedStatement` | [Database.chay](mailserver/src/mailserver/CoSoDuLieu.java#L106) |
| Gửi cho 3 người mà lỗi giữa chừng? | Cả lượt gửi nằm trong 1 giao dịch, lỗi thì rollback hết | [Database.giaoDich](mailserver/src/mailserver/CoSoDuLieu.java#L87), [MailStore.guiThu](mailserver/src/mailserver/CoSoDuLieu.java#L515) |
| Chống mạo danh người gửi? | `MAIL FROM` phải trùng tài khoản đã `AUTH`, không thì mã 553 | [SmtpSession.mail](mailserver/src/mailserver/giaothuc/Smtp.java#L105) |
| Bcc giấu thế nào? | Bcc chỉ nằm ở `RCPT TO`, không ghi vào header; bản lưu cho người nhận bỏ Bcc | [MimeBuilder.build](mailclient/src/mailclient/giaothuc/Smtp.java#L90), [MailStore.deliver](mailserver/src/mailserver/CoSoDuLieu.java#L523) |
| Tệp đính kèm gửi thế nào? | MIME `multipart/mixed`, tệp đổi sang base64, mỗi dòng 76 ký tự | [MimeBuilder.build](mailclient/src/mailclient/giaothuc/Smtp.java#L90), [Mime.phanTich](mailserver/src/mailserver/CoSoDuLieu.java#L680) |
| Nhắn cho người đang offline? | Lưu vào CSDL (`delivered = 0`), lúc họ đăng nhập thì giao | [ChatSession.login](mailserver/src/mailserver/giaothuc/Chat.java#L89), [ChatStore.layTinCho](mailserver/src/mailserver/CoSoDuLieu.java#L811) |
| Rớt mạng thì chat biết bằng cách nào? | 30 giây gửi `PING` 1 lần, 90 giây không nghe gì là mất mạng; 5 giây sau tự nối lại | [ChatClient](mailclient/src/mailclient/giaothuc/Chat.java#L22), [ChatController.matKetNoi](mailclient/src/mailclient/ui/ManChat.java#L108) |
| Đăng nhập cùng tài khoản ở 2 máy? | Phiên chat cũ nhận `KICK` và không tự nối lại (nếu không 2 máy sẽ đá nhau mãi) | [ChatHub.register](mailserver/src/mailserver/giaothuc/Chat.java#L201) |
| TLS làm thế nào? | Đang nói chuyện thường, gửi `STARTTLS`, hai bên bắt tay rồi bọc lại socket cũ. Chứng chỉ tự ký, client nhớ dấu vân tay như SSH. Qua Internet thì mã hóa ngay từ đầu, chứng chỉ thật, Java tự kiểm tra đúng tên miền | [Session.batTls](mailserver/src/mailserver/giaothuc/Tcp.java#L155), [TlsClient.checkServerTrusted](mailclient/src/mailclient/giaothuc/Tls.java#L42), [Internet.vaoCua](mailclient/src/mailclient/giaothuc/Internet.java#L44) |
| Gọi thoại, gọi video đi qua đâu? | Báo hiệu qua TCP (kênh chat), tiếng và hình qua UDP; server chỉ chuyển tiếp khi đúng mã 64 bit | [CallHub.vao](mailserver/src/mailserver/giaothuc/CuocGoi.java#L64), [CallHub.chuyen](mailserver/src/mailserver/giaothuc/CuocGoi.java#L103) |
| Một ảnh video lớn hơn 1 gói UDP thì sao? | Chia ảnh JPEG thành các mảnh 1200 byte có đánh số; bên nhận đủ mảnh mới ghép lại, thiếu thì bỏ ảnh đó và chờ ảnh sau | [VoiceClient.guiHinh](mailclient/src/mailclient/giaothuc/CuocGoi.java#L112), [VoiceClient.ghepHinh](mailclient/src/mailclient/giaothuc/CuocGoi.java#L159) |
| Nhiều người nói cùng lúc thì trộn tiếng ở đâu? | Server không trộn, chỉ gửi kèm tên người nói. Client mở cho mỗi người một loa, hệ điều hành tự trộn | [VoiceClient.phat](mailclient/src/mailclient/giaothuc/CuocGoi.java#L141) |
| Java lấy hình webcam bằng gì? | Java không có sẵn, nên chạy chương trình `ffmpeg` và đọc các ảnh JPEG từ stdout của nó | [Camera](mailclient/src/mailclient/giaothuc/CuocGoi.java#L216) |
| Trong máy ảo VMware giao diện bị cắt cụt là vì sao? | Card màn hình ảo vẽ thiếu các ô 32 × 32 khi Java dùng XRender; tắt XRender thì Java tự vẽ bằng CPU | [MailClient.main](mailclient/src/mailclient/MailClient.java#L10) |
| Hai máy ở hai mạng khác nhau có dùng được không? | Được. Máy server nằm sau NAT nên bên ngoài không gọi thẳng vào được. Tailscale Funnel giữ sẵn 1 đường từ máy server ra ngoài và cấp 1 tên miền công khai; client gõ tên miền đó thì nối TLS tới cổng 443, đường hầm chuyển về cổng 5002 của server. Client gõ IP thì vẫn nối thẳng như trong LAN | [Internet.noi](mailclient/src/mailclient/giaothuc/Internet.java#L28), [CongInternet](mailserver/src/mailserver/giaothuc/Internet.java#L30) |
| Chỉ 1 cổng mà sao chạy được cả thư, chat và gọi? | Dòng đầu client gửi là tên dịch vụ; server đọc rồi giao socket cho đúng loại phiên, sau đó giao thức y như trong LAN | [CongInternet.phucVu](mailserver/src/mailserver/giaothuc/Internet.java#L40) |
| Hai client có nối thẳng với nhau không? | Không, mọi thứ đi qua server (mô hình client-server). Vì vậy chỉ máy server cần địa chỉ công khai | [ChatHub.sendTo](mailserver/src/mailserver/giaothuc/Chat.java#L217), [CallHub.chuyen](mailserver/src/mailserver/giaothuc/CuocGoi.java#L103) |
| Sao tiếng gọi qua Internet lại dùng TCP? | Đường hầm chỉ chuyển TCP. TCP mất gói thì phải chờ gửi lại nên tiếng dễ trễ dần; hàng đợi chỉ giữ 60 gói, đầy nửa thì bỏ hình, đầy hẳn thì bỏ gói cũ nhất | [VoiceSession.xepHang](mailserver/src/mailserver/giaothuc/CuocGoi.java#L147) |
| Server ở xa, mỗi lần hỏi đáp mất 0,2 giây, sao tải thư vẫn nhanh? | Gửi liền 50 lệnh `RETR` rồi mới đọc 50 trả lời (pipelining), không chờ từng thư một | [Conn.hoiLienTiep](mailclient/src/mailclient/giaothuc/Tcp.java#L111) |
| Qua đường hầm thì server có biết IP thật của client không? | Có. Socket chỉ thấy `127.0.0.1`, nhưng đường hầm chèn dòng `PROXY TCP4 <IP thật>` ở đầu | [Session.tuInternet](mailserver/src/mailserver/giaothuc/Tcp.java#L105) |
| Client chạy trên Linux có phải viết lại không? | Không. Java chạy trên máy ảo JVM nên cùng 1 file `qsmail-client.jar` chạy trên cả Windows và Linux. Chỉ khác ở emoji: phông màu của Linux thì Java không vẽ được, app hiện tên hình thay vào | [Theme.thayEmoji](mailclient/src/mailclient/ui/DoDungChung.java#L90), [Theme.veDuoc](mailclient/src/mailclient/ui/DoDungChung.java#L84) |
| Mở ra Internet có an toàn không? | Cổng 5002 chỉ nghe trong máy nên bắt buộc đi qua đường hầm có TLS; 10 giây không gửi đúng tên dịch vụ thì đóng; lệnh `FORGOT` từ Internet bị từ chối. Không dùng thì tắt server | [CongInternet.noiNghe](mailserver/src/mailserver/giaothuc/Internet.java#L36), [Pop3Session.truocDangNhap](mailserver/src/mailserver/giaothuc/Pop3.java#L82) |
| Mỗi câu SQL có mở kết nối mới không? | Không. Chạy xong thì kết nối được cất vào hàng đợi `RANH` (giữ tối đa 20 cái) cho câu sau dùng lại, gọi là connection pool, vì đăng nhập SQL Server mỗi lần mất khoảng 0,3 giây. Kết nối gặp lỗi thì đóng hẳn; kết nối đã chết (SQL Server vừa khởi động lại) thì mở cái mới | [Database.voiKetNoi](mailserver/src/mailserver/CoSoDuLieu.java#L119), [Database.layKetNoi](mailserver/src/mailserver/CoSoDuLieu.java#L135) |
| Các bảng CSDL tạo ở đâu? | Tự tạo lúc khởi động, chạy lại nhiều lần vẫn an toàn | [Database.init](mailserver/src/mailserver/CoSoDuLieu.java#L201) |
| Chế độ tự test không cần SQL Server là sao? | Server chính luôn dùng SQL Server. Chạy với tham số `-Dtest` thì cùng code đó dùng H2, một hệ quản trị CSDL nằm trong 1 file `.jar`, chạy ngay trong server. Đổi được vì mọi câu SQL đều đi qua `Database`; cổng cộng thêm 10000 và chỉ nghe `127.0.0.1` nên không lẫn với server chính | [Config.TEST](mailserver/src/mailserver/Config.java#L21), [CsdlTest](mailserver/src/mailserver/CoSoDuLieu.java#L300), [Database.ketNoi](mailserver/src/mailserver/CoSoDuLieu.java#L145) |

## 5. Đi theo 1 thao tác từ đầu tới cuối

**Gửi 1 lá thư**
1. [ComposePopup.gui](mailclient/src/mailclient/ui/ManThu.java#L779): gom các ô nhập thành 1 `Draft` → [MailController.gui](mailclient/src/mailclient/ui/ManThu.java#L155): chạy ở luồng nền
2. [SmtpClient.guiThu](mailclient/src/mailclient/giaothuc/Smtp.java#L28): mở TCP tới cổng 2525 (khác mạng thì qua [Internet.noi](mailclient/src/mailclient/giaothuc/Internet.java#L28)), gửi `EHLO`, `AUTH PLAIN`, `MAIL FROM`, `RCPT TO`, `DATA`; nội dung do [MimeBuilder.build](mailclient/src/mailclient/giaothuc/Smtp.java#L90) dựng
3. Server: [TcpServer.run](mailserver/src/mailserver/giaothuc/Tcp.java#L49) nhận kết nối → [Session.run](mailserver/src/mailserver/giaothuc/Tcp.java#L120) đọc từng lệnh → [SmtpSession.xuLy](mailserver/src/mailserver/giaothuc/Smtp.java#L59) chọn hàm
4. [SmtpSession.data](mailserver/src/mailserver/giaothuc/Smtp.java#L132) → [SmtpSession.nhanThu](mailserver/src/mailserver/giaothuc/Smtp.java#L168) đọc tới dòng `.` → [Mime.phanTich](mailserver/src/mailserver/CoSoDuLieu.java#L680) tách chữ và tệp
5. [MailStore.guiThu](mailserver/src/mailserver/CoSoDuLieu.java#L515): lưu vào SQL Server trong 1 giao dịch (mỗi người nhận 1 bản + 1 bản "Đã gửi")
6. [ChatHub.baoThuMoi](mailserver/src/mailserver/giaothuc/Chat.java#L234): đẩy `NEWMAIL` cho người nhận đang online → client họ gọi [MailController.taiLai](mailclient/src/mailclient/ui/ManThu.java#L56)

**Tải hộp thư**
1. [Pop3Client.taiThu](mailclient/src/mailclient/giaothuc/Pop3.java#L57): `USER`, `PASS`, `LIST`, `UIDL`, `XSTATE`, rồi `RETR` những thư chưa có, cuối cùng `QUIT`
2. Server: [Pop3Session.pass](mailserver/src/mailserver/giaothuc/Pop3.java#L102) khóa hộp thư và chụp danh sách bằng [MailStore.list](mailserver/src/mailserver/CoSoDuLieu.java#L554); `RETR` trả về [Mail.render](mailserver/src/mailserver/CoSoDuLieu.java#L476)
3. Client: [Mail.parse](mailclient/src/mailclient/DuLieu.java#L66) tách header, nội dung → [MailPanel.hienThu](mailclient/src/mailclient/ui/ManThu.java#L298) → [MailPanel.veLai](mailclient/src/mailclient/ui/ManThu.java#L313) lọc theo thư mục → [MailRow](mailclient/src/mailclient/ui/ManThu.java#L434) vẽ từng dòng

**Nhắn 1 tin**
1. [ChatPanel.gui](mailclient/src/mailclient/ui/ManChat.java#L529) → [ChatController.guiTin](mailclient/src/mailclient/ui/ManChat.java#L222) → [ChatClient.gui](mailclient/src/mailclient/giaothuc/Chat.java#L56) (luồng `chat-gui`) gửi `MSG ban xin chao`
2. Server: [ChatSession.tinRieng](mailserver/src/mailserver/giaothuc/Chat.java#L107) lưu CSDL, gửi cho cả 2 bên bằng [ChatHub.sendTo](mailserver/src/mailserver/giaothuc/Chat.java#L217)
3. Bên nhận: [ChatClient.docMai](mailclient/src/mailclient/giaothuc/Chat.java#L63) (luồng `chat-doc`) → [ChatController.xuLy](mailclient/src/mailclient/ui/ManChat.java#L126) → [ChatController.nhanTin](mailclient/src/mailclient/ui/ManChat.java#L141) → [ChatBubble.tao](mailclient/src/mailclient/ui/ManChat.java#L552) vẽ bong bóng

**Gọi nhóm (thoại hoặc video)**
1. A bấm nút gọi trong nhóm: [ChatController.goi](mailclient/src/mailclient/ui/ManChat.java#L297) gửi `CALL id VIDEO` → [CallHub.goi](mailserver/src/mailserver/giaothuc/CuocGoi.java#L54) → các thành viên đang online nhận `CALL id a VIDEO`, hiện [CallDialog](mailclient/src/mailclient/ui/ManChat.java#L692). Nhóm đang có cuộc gọi thì A vào luôn cuộc đó
2. B bấm Nghe: `ACCEPT id` → [CallHub.vao](mailserver/src/mailserver/giaothuc/CuocGoi.java#L64) → B nhận `CALLOK id ma` → [ChatController.noiMay](mailclient/src/mailclient/ui/ManChat.java#L313); mọi người trong cuộc gọi nhận `CALLWHO id a,b` → [CallDialog.datNguoi](mailclient/src/mailclient/ui/ManChat.java#L761) xếp lại các ô
3. [VoiceClient.guiTiengMai](mailclient/src/mailclient/giaothuc/CuocGoi.java#L87) đọc micro, [Camera](mailclient/src/mailclient/giaothuc/CuocGoi.java#L216) → [VoiceClient.guiHinh](mailclient/src/mailclient/giaothuc/CuocGoi.java#L112) gửi hình, đều qua UDP → [UdpServer.chuyenCuocGoi](mailserver/src/mailserver/giaothuc/Udp.java#L54) → [CallHub.chuyen](mailserver/src/mailserver/giaothuc/CuocGoi.java#L103) gửi cho những người khác → [VoiceClient.nhan](mailclient/src/mailclient/giaothuc/CuocGoi.java#L127). Client ở mạng khác gửi TCP → [VoiceSession.run](mailserver/src/mailserver/giaothuc/CuocGoi.java#L131)
4. Cúp máy, từ chối hay rớt mạng: [CallHub.roi](mailserver/src/mailserver/giaothuc/CuocGoi.java#L78) → người còn lại nhận `CALLWHO` mới; chỉ còn 1 người và không chờ ai nữa thì cả nhóm nhận `CALLEND`

**Client ở mạng khác kết nối vào**
1. [Conn (hàm tạo)](mailclient/src/mailclient/giaothuc/Tcp.java#L26) hỏi [Internet.la](mailclient/src/mailclient/giaothuc/Internet.java#L21): địa chỉ có chữ sau dấu chấm là tên miền, không phải IP
2. [Internet.noi](mailclient/src/mailclient/giaothuc/Internet.java#L28) chọn 1 trong các IP của tên miền → [Internet.vaoCua](mailclient/src/mailclient/giaothuc/Internet.java#L44) nối tới cổng 443, bắt tay TLS, gửi 1 dòng tên dịch vụ, ví dụ `POP3`
3. Tailscale chuyển kết nối về `127.0.0.1:5002` của máy server → [CongInternet.phucVu](mailserver/src/mailserver/giaothuc/Internet.java#L40) đọc dòng `PROXY` (IP thật) và dòng `POP3`, tạo `Pop3Session`
4. Từ đây chạy như trong LAN: [Session.run](mailserver/src/mailserver/giaothuc/Tcp.java#L120) → [Pop3Session.xuLy](mailserver/src/mailserver/giaothuc/Pop3.java#L58)

## 6. Thầy bảo sửa tại chỗ thì sửa ở đâu

Các đoạn dưới đây đã được chạy thử, chép vào là chạy.

| Yêu cầu | Sửa |
|---|---|
| Đổi cổng | Không cần sửa code: thêm `"vmArgs": "-Dsmtp.port=25"` vào cả **1. MailServer** và **2. MailClient** trong `.vscode/launch.json`. Hoặc sửa số trong [Config (server)](mailserver/src/mailserver/Config.java#L26) **và** [Config (client)](mailclient/src/mailclient/Config.java#L15) |
| Đổi số client tối đa | [SO_CLIENT_TOI_DA](mailserver/src/mailserver/Config.java#L42). Để thử: đặt bằng 1, mở 2 cửa sổ `telnet 127.0.0.1 1100`, cửa sổ thứ hai bị từ chối |
| Đổi giới hạn tệp đính kèm | [TEP_TOI_DA](mailserver/src/mailserver/Config.java#L44) (server) **và** [TEP_THU_TOI_DA](mailclient/src/mailclient/Config.java#L28) (client); `DU_LIEU_TOI_DA` phải lớn hơn khoảng 1,4 lần vì base64 làm tệp phình ra |
| Đổi mật khẩu cấp lại `Admin123` | [MAT_KHAU_CAP_LAI](mailserver/src/mailserver/CoSoDuLieu.java#L336) |
| Đổi màu, cỡ chữ | Các hằng số đầu file [Theme](mailclient/src/mailclient/ui/DoDungChung.java#L49) |
| Đổi thời gian quét thư hẹn giờ | Số `5000` (mili giây) trong [DelayedSender.run](mailserver/src/mailserver/giaothuc/Smtp.java#L222) |
| Cho gửi ra domain khác | Điều kiện `aCong >= 0 && …` trong [SmtpSession.rcpt](mailserver/src/mailserver/giaothuc/Smtp.java#L120) |

**Thêm 1 lệnh SMTP** `TIME`: thêm 1 dòng vào `switch` của [SmtpSession.xuLy](mailserver/src/mailserver/giaothuc/Smtp.java#L59)
```java
case "TIME" -> "250 " + java.time.LocalTime.now();
```

**Thêm 1 lệnh POP3** `TIME` (dùng sau khi đăng nhập): thêm vào `switch` của [Pop3Session.trongHopThu](mailserver/src/mailserver/giaothuc/Pop3.java#L117)
```java
case "TIME" -> "+OK " + java.time.LocalTime.now();
```

**Thêm 1 lệnh chat** `TIME`: server thêm vào [ChatSession.xuLy](mailserver/src/mailserver/giaothuc/Chat.java#L65), client nhận ở [ChatController.xuLy](mailclient/src/mailclient/ui/ManChat.java#L126), client gửi bằng `gui("TIME")`
```java
case "TIME":     return "TIME " + java.time.LocalTime.now();        // server: ChatSession
```
```java
case "TIME" -> khung.thongBao("Giờ của server: " + thamSo);         // client: ChatController
```

**Thêm 1 thư mục** (ví dụ "Có tệp đính kèm"): thêm 1 dòng vào `enum ThuMuc` ở đầu [MailPanel](mailclient/src/mailclient/ui/ManThu.java#L207), trước dòng `THUNG_RAC`
```java
CO_TEP("Có tệp đính kèm", Icons.ATTACH, "Chưa có thư nào có tệp", m -> !m.tep.isEmpty() && !m.isTrash()),
```

**Thêm 1 nút ở cửa sổ soạn thư**: thêm 1 dòng vào [ComposePopup.thanhCongCu](mailclient/src/mailclient/ui/ManThu.java#L693), trước `nut[1]);`
```java
nut(Icons.CLOCK, "Chèn giờ hiện tại", () -> chen(java.time.LocalTime.now().toString())),
```

**Thêm 1 mục vào menu chuột phải của thư**: thêm vào [MailPanel.menuDong](mailclient/src/mailclient/ui/ManThu.java#L400), trước dòng `menu.muc(m.isTrash() …`
```java
menu.muc("Xem dung lượng", () -> khung.thongBao("Thư này nặng " + Mail.coChu(m.kichThuoc)));
```

**Thêm 1 cột vào bảng `mails`**: thêm vào [Database.init](mailserver/src/mailserver/CoSoDuLieu.java#L201) (cạnh các dòng `themCot` có sẵn), rồi ghi cột đó trong [MailStore.luu](mailserver/src/mailserver/CoSoDuLieu.java#L541) và đọc trong [MailStore.docThu](mailserver/src/mailserver/CoSoDuLieu.java#L565)
```java
themCot("mails", "uu_tien", "INT NOT NULL DEFAULT 0");
```

## 7. Tên cũ → tên mới

Tên lớp cũ được giữ nguyên, nhưng nhiều lớp nay nằm chung 1 file (xem mục 2). Báo cáo ghi `SmtpSession.java` thì bấm `Ctrl+T` gõ `SmtpSession`. Những hàm báo cáo có nhắc cũng giữ nguyên: `init, run, reject, register, authenticate, exists, idOf, allUsernames, importLegacyIfEmpty, ensureDefaultMailboxes, deliver, deliverSentCopy, list, delete, render, size, parse, isSent`.

| Lớp | Tên cũ → tên mới |
|---|---|
| server **Config** | `SMTP_PORT` → `CONG_SMTP`, `POP3_PORT` → `CONG_POP3`, `CHAT_PORT` → `CONG_CHAT`, `DB_HOST` → `DB_MAY`, `DB_NAME` → `DB_TEN`, `MAIL_DOMAIN` → `TEN_MIEN`, `MAX_CLIENTS` → `SO_CLIENT_TOI_DA`, `MAX_MESSAGE_BYTES` → `VAN_BAN_TOI_DA`, `MAX_ATTACHMENT_BYTES` → `TEP_TOI_DA`, `SESSION_TIMEOUT_MS` → `CHO_TOI_DA_MS` |
| server **TcpServer** | `name` → `ten`, `sessionFactory` → `taoPhien`, `busyReply` → `cauBaoBan`, port và pool giữ nguyên |
| server **Database** | `get` → `ketNoi`, các đoạn PreparedStatement lặp lại gom vào `truyVan` `motDong` `capNhat` `them` `giaoDich` |
| server **UserStore** | `normalize` → `chuanHoa`, `resetPassword` → `datLaiMatKhau`, `changePassword` → `doiMatKhau`, `hash` → `bam` |
| server **MailStore** | `send` → `guiThu`, `saveDraft` → `luuNhap`, `getAttachment` → `layTep`, `setStarred` → `ganSao`, `setSnooze` → `tamAn`, `move` → `chuyen`, `restore` → `khoiPhuc`, `emptyTrash` → `donThungRac`, `sender` → `nguoiGui`, `to` → `nguoiNhan`, `subject` → `tieuDe`, `body` → `noiDung`, `sentAt` → `ngayGui`, `mailbox` → `hopThu`, `origMailbox` → `hopThuCu`, `starred` → `coSao`, `snoozeUntil` → `anDen`, `attachments` → `tep` |
| server **Mime** | `parse` → `phanTich`, `splitBlock` → `tachKhoi`, `splitParts` → `tachPhan`, `decode` → `giaiMa`, `param` → `thamSo`, `filename` → `tenTep`, `addresses` → `tachDiaChi` |
| server **SmtpSession** | `handle` → `xuLy`, `doAuth` → `auth`, `doMail` → `mail`, `doRcpt` → `rcpt`, `doData` → `data`, `doSave` → `save`, `readData + parseOrReject` → `nhanThu`, `resetTransaction` → `lamLai`, `extractAddress` → `tachDiaChi`, `reply` → `Session.gui`, `authUser` → `nguoiDung`, `rcptTo` → `nguoiNhan` |
| server **Pop3Session** | `handle` → `xuLy`, `valid + index` → `chiSo`, `writeMultiline` → `Session.guiNhieuDong`, `releaseLock` → `ketThuc`, `send` → `Session.gui`, `state` → `trangThai`, `messages` → `thu`, `deleted` → `choXoa` |
| server **ChatSession** | `handle` → `xuLy`, `groupCreate` → `taoNhom`, `groupAdd` → `themNguoi`, `groupLeave` → `roiNhom`, `groupMessage` → `tinNhom`, `groupHistory` → `lichSuNhom`, `announce` → `thongBao`, `push` → `phat` |
| server **ChatHub** | `userListLine` → `danhSach`, `notifyNewMail` → `baoThuMoi` |
| server **ChatStore** | `save` → `luu`, `history` → `lichSu`, `takePending` → `layTinCho` |
| server **GroupStore** | `create` → `tao`, `addMembers` → `them`, `leave` → `roi`, `post` → `dangTin`, `groupsOf` → `nhomCua`, `isMember` → `laThanhVien`, `history` → `lichSu`, `takePending` → `layTinCho`, `markDelivered` → `danhDauDaNhan` |
| client **Mail** | `from` → `nguoiGui`, `to` → `nguoiNhan`, `date` → `ngay`, `subject` → `tieuDe`, `body` → `noiDung`, `mailbox` → `hopThu`, `starred` → `coSao`, `snoozeUntil` → `anDen`, `attachments` → `tep`, `outgoing` → `cuaMinh`, `subjectOrDefault` → `tieuDeHien`, `snippet` → `trichDoan`, `shortNames` → `tenNgan`, `formatSize` → `coChu`, `shortDate` → `ngayNgan`, `longDate` → `ngayDai` |
| client **ReadState** | `isRead` → `daDoc`, `markRead` → `danhDau` |
| client **Conn** | `send` → `gui`, `read` → `doc`, `sendLines` → `guiNhieuDong`, `expect` → `cho` |
| client **SmtpClient** | `sendMail` → `guiThu`, `saveDraft` → `luuNhap`, `login` → `dangNhap` |
| client **Pop3Client** | `login` → `dangNhap`, `fetchInbox` → `taiThu`, `fetchAttachment` → `taiTep`, `command` → `lenh`, `register` → `dangKy`, `forgotPassword` → `quenMatKhau`, `changePassword` → `doiMatKhau` |
| client **ChatClient** | `send` → `gui`, `readLoop` → `docMai` |
| client **MainFrame** | `login` → `dangNhap`, `register` → `dangKy`, `forgotPassword` → `quenMatKhau`, `openChangePasswordDialog` → `doiMatKhau`, `logout` → `dangXuat`, `async` → `chayNen`, `notice` → `thongBao`, `layoutOverlay` → `xepLopNoi`, `openCompose` → `MailController.soanMoi`, `openReply` → `MailController.traLoi`, `starMail` → `MailController.ganSao`, `snoozeMail` → `MailController.tamAn`, `restoreMail` → `MailController.khoiPhuc`, `deleteMail` → `MailController.xoaHan`, `downloadAttachment` → `MailController.luuTep`, `refreshInbox` → `MailController.lamMoi` |
| client **AuthPanel** | `setMode` → `doiCheDo`, `submit` → `gui`, `showError` → `baoLoi`, `showInfo` → `thongTin`, `setLoginFields` → `dien` |
| client **DashboardPanel** | `RailButton` → `NutMuc`, `showInbox` → `mo`, `setMailUnread + setChatUnread + setGroupUnread` → `datSo`, `setUser` → `datTen` |
| client **MailPanel** | `setFolder` → `mo`, `showMails` → `hienThu`, `rebuild` → `veLai`, `setFilter` → `loc`, `showInbox` → `moHopThuDen`, `isUnread` → `chuaDoc`, `showSnoozeMenu` → `menuTamAn`, `confirmDeleteForever` → `xoa`, `Reader` → `MailReader.MailReader` |
| client **ComposePopup** | `open` → `mo`, `doSend` → `gui`, `saveAndClose` → `luuVaDong`, `discard` → `huy`, `attachFiles` → `chonTep`, `rebuildAttachments` → `veTep`, `insertLink` → `chenLienKet`, `insertSignature` → `chenChuKy`, `showSendMenu` → `menuGui`, `setSending` → `dangGui` |
| client **ChatPanel** | `selectKey` → `mo`, `rebuildList` → `veDanhSach`, `updateHeader` → `veDauTrang`, `sendCurrent` → `gui`, `scrollToBottom` → `xuongCuoi`, `createMessageComponent` → `ChatBubble.tao`, `connect` → `ChatController.ketNoi`, `applyUsers + applyPresence + applyMessage + applyGroup` → `ChatController.xuLy`, `attachChatFile` → `ChatController.guiTep`, `createGroup` → `ChatController.taoNhom`, `addPeople` → `ChatController.themNguoi`, `leaveGroup` → `ChatController.roiNhom`, `saveReceivedFile` → `ChatController.luuTep` |
| client **Theme** | `fit` → `vua`, `badge` → `huyHieu`, `pickFamily` → `chonChu`, `scroll` → `cuon`, `outline` → `vienNhap`, `avatarColor` → `mauCua`, `aa` → `muot` |

## 8. Từ viết tắt hay gặp trong code

| Tên | Nghĩa | Tên | Nghĩa |
|---|---|---|---|
| `tk` | tài khoản (`Account`) | `kq` | kết quả |
| `ds` | danh sách | `khung` | cửa sổ chính (`MainFrame`) |
| `thu` / `tep` | thư / tệp đính kèm | `man` | màn hình (`ChatPanel`) |
| `tu` / `den` | từ (người gửi) / đến (người nhận) | `luc` | thời điểm (mili giây từ 1970) |
| `vao` / `ra` | luồng đọc / luồng ghi của socket | `khoa` | khóa của 1 cuộc trò chuyện: tên người, `#id` nhóm, `*` chung |
| `lenh` / `thamSo` | lệnh / phần sau lệnh | `khiBam`, `khiLoi` | việc làm khi bấm nút, khi có lỗi |
| `coSao` / `anDen` / `guiLuc` | có gắn sao / tạm ẩn đến lúc / hẹn gửi lúc | `hopThu` / `hopThuCu` | thư mục đang chứa / thư mục trước khi vào thùng rác |
