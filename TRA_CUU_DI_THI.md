# Tra cứu nhanh khi đi thi

> Mở file này trong VS Code rồi bấm `Ctrl+Shift+V` (xem trước): **bấm vào tên hàm là nhảy tới đúng dòng code**.

## 1. Tìm code trong 5 giây

| Muốn | Cách làm trong VS Code |
|---|---|
| Chạy app | `Ctrl+Shift+D`, chọn **1. MailServer** rồi bấm ▷, chờ `=== Mail Server dang chay ===`; sau đó chọn **2. MailClient** rồi bấm ▷, bấm mấy lần thì có bấy nhiêu cửa sổ (**3. Mở 5 MailClient** mở 5 cái cùng lúc) |
| Tự test, máy không có SQL Server | Chọn **4. Tự test trên 1 máy** rồi bấm ▷: server test và 3 client `an`, `binh`, `cuong` tự mở, chỉ việc bấm **Đăng nhập**. Dữ liệu và cổng riêng, không đụng tới server chính |
| Tìm theo chức năng | `Ctrl+Shift+F`, gõ mã chức năng, ví dụ `[FR12]`: hiện mọi chỗ liên quan ở cả client lẫn server (bảng mã ở mục 3) |
| Tìm theo tiếng Việt | `Ctrl+Shift+F`, gõ **không dấu**: `gui thu`, `dang ky`, `khoa hop thu`. Chú thích trong code đều viết không dấu |
| Mở file | `Ctrl+P`, gõ tên chức năng hoặc tên lớp, ví dụ `nhantin`, `guithu`, `ChatPanel`, `SmtpClient` |
| Mở 1 lớp, ví dụ `SmtpSession` | `Ctrl+T`, gõ tên lớp (chờ góc dưới hiện **Java: Ready**) |
| Xem mọi hàm trong 1 file | `Ctrl+Shift+O` |
| Tới chỗ viết hàm / xem ai gọi hàm | `F12` / `Shift+F12` |

Đầu mỗi file có tóm tắt; trong mỗi lớp, các phần ngăn nhau bằng dòng `// ===== ten phan =====`.

## 2. Thầy hỏi "dùng giao thức gì?": mở thư mục, tên thư mục chính là câu trả lời

Trong VS Code mở `mailclient/src/mailclient/giaothuc/`. Mỗi chức năng 1 thư mục, tên có dạng **`chucnang_giaothuc`**. Bên server có thư mục **cùng tên**. Hai dòng đầu mỗi file ghi sẵn giao thức, cổng và đường đi của lệnh để đọc cho thầy nghe.

| Thầy hỏi | Trả lời | Thư mục | Màn hình (bấm nút) | Phần mạng ở client | Server |
|---|---|---|---|---|---|
| Nhắn tin dùng gì? | Giao thức tự thiết kế trên **TCP** cổng 5000 | `nhantin_tcp` | [ChatPanel](mailclient/src/mailclient/giaothuc/nhantin_tcp/ChatPanel.java) | [ChatClient](mailclient/src/mailclient/giaothuc/nhantin_tcp/ChatClient.java) | [ChatSession](mailserver/src/mailserver/giaothuc/nhantin_tcp/ChatSession.java), [ChatHub](mailserver/src/mailserver/giaothuc/nhantin_tcp/ChatHub.java) |
| Gửi thư dùng gì? | **SMTP** (TCP cổng 2525) | `guithu_smtp` | [ComposePopup](mailclient/src/mailclient/giaothuc/guithu_smtp/ComposePopup.java) | [SmtpClient](mailclient/src/mailclient/giaothuc/guithu_smtp/SmtpClient.java) | [SmtpSession](mailserver/src/mailserver/giaothuc/guithu_smtp/SmtpSession.java) |
| Nhận thư dùng gì? | **POP3** (TCP cổng 1100) | `nhanthu_pop3` | [MailPanel](mailclient/src/mailclient/giaothuc/nhanthu_pop3/MailPanel.java), đọc thư [MailReader](mailclient/src/mailclient/giaothuc/nhanthu_pop3/MailReader.java) | [Pop3Client](mailclient/src/mailclient/giaothuc/nhanthu_pop3/Pop3Client.java) | [Pop3Session](mailserver/src/mailserver/giaothuc/nhanthu_pop3/Pop3Session.java) |
| Đăng nhập, đăng ký dùng gì? | **POP3**, lệnh `USER` `PASS` `REG` | `dangnhap_pop3` | [AuthPanel](mailclient/src/mailclient/giaothuc/dangnhap_pop3/AuthPanel.java) | [Pop3Client](mailclient/src/mailclient/giaothuc/nhanthu_pop3/Pop3Client.java) | [Pop3Session](mailserver/src/mailserver/giaothuc/nhanthu_pop3/Pop3Session.java), [UserStore](mailserver/src/mailserver/csdl/UserStore.java) |
| Gọi thoại, gọi video dùng gì? | Tiếng và hình: **UDP** cổng 5001. Đổ chuông, nghe, cúp máy: TCP (kênh chat) | `goi_udp` | [CallDialog](mailclient/src/mailclient/giaothuc/goi_udp/CallDialog.java) | [VoiceClient](mailclient/src/mailclient/giaothuc/goi_udp/VoiceClient.java), [Camera](mailclient/src/mailclient/giaothuc/goi_udp/Camera.java) | [CallHub](mailserver/src/mailserver/giaothuc/goi_udp/CallHub.java), [UdpServer](mailserver/src/mailserver/giaothuc/timmaychu_udp/UdpServer.java) |
| Tìm máy chủ dùng gì? | **UDP broadcast** cổng 5001 | `timmaychu_udp` | [AuthPanel](mailclient/src/mailclient/giaothuc/dangnhap_pop3/AuthPanel.java) (nút Tìm máy chủ) | [ServerFinder](mailclient/src/mailclient/giaothuc/timmaychu_udp/ServerFinder.java) | [UdpServer](mailserver/src/mailserver/giaothuc/timmaychu_udp/UdpServer.java) |
| Tạo nhóm chat? | TCP cổng 5000, lệnh `GCREATE` `GADD` | `nhantin_tcp` | [GroupDialog](mailclient/src/mailclient/giaothuc/nhantin_tcp/GroupDialog.java) | [ChatClient](mailclient/src/mailclient/giaothuc/nhantin_tcp/ChatClient.java) | [ChatSession](mailserver/src/mailserver/giaothuc/nhantin_tcp/ChatSession.java), [GroupStore](mailserver/src/mailserver/csdl/GroupStore.java) |
| Hẹn giờ gửi? | SMTP, tham số `HOLDUNTIL` | `guithu_smtp` | [ComposePopup](mailclient/src/mailclient/giaothuc/guithu_smtp/ComposePopup.java) | [SmtpClient](mailclient/src/mailclient/giaothuc/guithu_smtp/SmtpClient.java) | [DelayedSender](mailserver/src/mailserver/giaothuc/guithu_smtp/DelayedSender.java) |
| Socket TCP, đa luồng ở đâu? | 1 client = 1 thread, tối đa 200 | `ketnoi_tcp` | | [Conn](mailclient/src/mailclient/giaothuc/ketnoi_tcp/Conn.java) | [TcpServer](mailserver/src/mailserver/giaothuc/ketnoi_tcp/TcpServer.java), [Session](mailserver/src/mailserver/giaothuc/ketnoi_tcp/Session.java) |
| Mã hóa? | **TLS** 1.3 | `baomat_tls` | [AuthPanel](mailclient/src/mailclient/giaothuc/dangnhap_pop3/AuthPanel.java) (ô Mã hóa kết nối) | [TlsClient](mailclient/src/mailclient/giaothuc/baomat_tls/TlsClient.java) | [Tls](mailserver/src/mailserver/giaothuc/baomat_tls/Tls.java) |
| Hai máy khác mạng? | TLS cổng 443 qua đường hầm Tailscale | `khacmang_internet` | [AuthPanel](mailclient/src/mailclient/giaothuc/dangnhap_pop3/AuthPanel.java) (gõ tên miền) | [Internet](mailclient/src/mailclient/giaothuc/khacmang_internet/Internet.java) | [CongInternet](mailserver/src/mailserver/giaothuc/khacmang_internet/CongInternet.java), [VoiceSession](mailserver/src/mailserver/giaothuc/goi_udp/VoiceSession.java) |
| Lưu dữ liệu, SQL? | SQL Server, JDBC | `mailserver/csdl` | | (client không dùng SQL) | [Database](mailserver/src/mailserver/csdl/Database.java), [UserStore](mailserver/src/mailserver/csdl/UserStore.java), [MailStore](mailserver/src/mailserver/csdl/MailStore.java), [ChatStore](mailserver/src/mailserver/csdl/ChatStore.java), [GroupStore](mailserver/src/mailserver/csdl/GroupStore.java) |

**Sơ đồ chạy của client**

```
MailClient → MainFrame (giao diện chính)
               ├─ MailPanel     xem thư   → MailController → Pop3Client  ─┐
               ├─ ComposePopup  soạn thư  → MailController → SmtpClient  ─┼─ Conn (TCP) ─→ MailServer
               ├─ ChatPanel     nhắn tin  → ChatController → ChatClient  ─┘
               └─ CallDialog    gọi       → VoiceClient ───── UDP ───────────────────→ MailServer
```

```
mailclient/src/mailclient/                     mailserver/src/mailserver/
  MailClient       main                          MailServer       main, chạy 6 thread
  giaothuc/        ★ phần cần giải thích         giaothuc/        ★ thư mục cùng tên với client
    guithu_smtp/     ComposePopup, SmtpClient      guithu_smtp/     SmtpServer, SmtpSession, DelayedSender
    nhanthu_pop3/    MailPanel, MailReader,        nhanthu_pop3/    Pop3Server, Pop3Session
                     MailController, Pop3Client
    dangnhap_pop3/   AuthPanel                     (đăng nhập nằm trong Pop3Session)
    nhantin_tcp/     ChatPanel, ChatBubble,        nhantin_tcp/     ChatServer, ChatSession, ChatHub
                     GroupDialog, ChatController,
                     ChatClient
    goi_udp/         CallDialog, VoiceClient,      goi_udp/         CallHub, VoiceSession
                     Camera
    timmaychu_udp/   ServerFinder                  timmaychu_udp/   UdpServer (chuyển cả tiếng, hình cuộc gọi)
    ketnoi_tcp/      Conn                          ketnoi_tcp/      TcpServer, Session
    baomat_tls/      TlsClient                     baomat_tls/      Tls
    khacmang_internet/ Internet                    khacmang_internet/ CongInternet
  ui/              MainFrame, DoDungChung        csdl/            toàn bộ SQL
  DuLieu           Account, Mail, Draft...       Config           cổng, SQL Server, các giới hạn
  Config           cổng, thời gian chờ
```

`MailController`, `ChatController` là phần "bấm nút thì làm gì", đứng giữa màn hình và phần mạng. `MailRow` nằm chung file với `MailPanel`, `MimeBuilder` nằm chung file với `SmtpClient`.

## 3. Chức năng → code ở đâu

| Mã | Chức năng | Client | Server | Lệnh mạng |
|---|---|---|---|---|
| FR01 | Đăng ký | [AuthPanel.gui](mailclient/src/mailclient/giaothuc/dangnhap_pop3/AuthPanel.java#L89) → [Pop3Client.dangKy](mailclient/src/mailclient/giaothuc/nhanthu_pop3/Pop3Client.java#L116) | [Pop3Session.truocDangNhap](mailserver/src/mailserver/giaothuc/nhanthu_pop3/Pop3Session.java#L71) → [UserStore.register](mailserver/src/mailserver/csdl/UserStore.java#L50) | `REG` |
| FR02 | Đăng nhập | [MainFrame.dangNhap](mailclient/src/mailclient/ui/MainFrame.java#L116) → [Pop3Client.dangNhap](mailclient/src/mailclient/giaothuc/nhanthu_pop3/Pop3Client.java#L22) | [Pop3Session.pass](mailserver/src/mailserver/giaothuc/nhanthu_pop3/Pop3Session.java#L91) → [UserStore.authenticate](mailserver/src/mailserver/csdl/UserStore.java#L41) | `USER`, `PASS` |
| FR03 | Soạn, gửi thư | [ComposePopup.gui](mailclient/src/mailclient/giaothuc/guithu_smtp/ComposePopup.java#L165) → [MailController.gui](mailclient/src/mailclient/giaothuc/nhanthu_pop3/MailController.java#L136) → [SmtpClient.guiThu](mailclient/src/mailclient/giaothuc/guithu_smtp/SmtpClient.java#L22) | [SmtpSession.data](mailserver/src/mailserver/giaothuc/guithu_smtp/SmtpSession.java#L122) → [MailStore.guiThu](mailserver/src/mailserver/csdl/MailStore.java#L69) | `EHLO` … `DATA` |
| FR04 | Cc/Bcc, liên kết, chữ ký, emoji, thư nháp | [ComposePopup.thanhCongCu](mailclient/src/mailclient/giaothuc/guithu_smtp/ComposePopup.java#L79), [QuickMenu.emoji](mailclient/src/mailclient/ui/DoDungChung.java#L885), [SmtpClient.luuNhap](mailclient/src/mailclient/giaothuc/guithu_smtp/SmtpClient.java#L36) | [SmtpSession.save](mailserver/src/mailserver/giaothuc/guithu_smtp/SmtpSession.java#L144) → [MailStore.luuNhap](mailserver/src/mailserver/csdl/MailStore.java#L83) | `SAVE` |
| FR05 | Hộp thư đến, thư chưa đọc | [Pop3Client.taiThu](mailclient/src/mailclient/giaothuc/nhanthu_pop3/Pop3Client.java#L52) → [MailPanel.hienThu](mailclient/src/mailclient/giaothuc/nhanthu_pop3/MailPanel.java#L112), [ReadState](mailclient/src/mailclient/DuLieu.java#L183) | [Pop3Session.trongHopThu](mailserver/src/mailserver/giaothuc/nhanthu_pop3/Pop3Session.java#L106) → [MailStore.list](mailserver/src/mailserver/csdl/MailStore.java#L108) | `LIST`, `UIDL`, `RETR` |
| FR06 | Hộp thư đã gửi | [MailPanel.ThuMuc](mailclient/src/mailclient/giaothuc/nhanthu_pop3/MailPanel.java#L25) | [MailStore.deliverSentCopy](mailserver/src/mailserver/csdl/MailStore.java#L80) | |
| FR07 | Đọc, trả lời, xóa thư | [MailReader.hien](mailclient/src/mailclient/giaothuc/nhanthu_pop3/MailReader.java#L67), [MailController.traLoi](mailclient/src/mailclient/giaothuc/nhanthu_pop3/MailController.java#L102), [MailController.xoaHan](mailclient/src/mailclient/giaothuc/nhanthu_pop3/MailController.java#L71) | [Pop3Session.quit](mailserver/src/mailserver/giaothuc/nhanthu_pop3/Pop3Session.java#L189) → [MailStore.delete](mailserver/src/mailserver/csdl/MailStore.java#L189) | `DELE`, `QUIT` |
| FR08 | Tìm thư (không cần gõ dấu) | [MailPanel.loc](mailclient/src/mailclient/giaothuc/nhanthu_pop3/MailPanel.java#L161) → [Mail.khop](mailclient/src/mailclient/DuLieu.java#L127) | | |
| FR09 | Báo thư mới tức thì | [ChatController.xuLy](mailclient/src/mailclient/giaothuc/nhantin_tcp/ChatController.java#L140) | [ChatHub.baoThuMoi](mailserver/src/mailserver/giaothuc/nhantin_tcp/ChatHub.java#L50) | `NEWMAIL` |
| FR10 | Chat riêng, chat chung | gửi [ChatController.guiTin](mailclient/src/mailclient/giaothuc/nhantin_tcp/ChatController.java#L205), nhận [ChatController.nhanTin](mailclient/src/mailclient/giaothuc/nhantin_tcp/ChatController.java#L124) | [ChatSession.tinRieng](mailserver/src/mailserver/giaothuc/nhantin_tcp/ChatSession.java#L96), [ChatSession.tinChung](mailserver/src/mailserver/giaothuc/nhantin_tcp/ChatSession.java#L104) → [ChatStore.luu](mailserver/src/mailserver/csdl/ChatStore.java#L20) | `MSG`, `ALL`, `HISTORY` |
| FR11 | Nhóm chat | [ChatController.taoNhom](mailclient/src/mailclient/giaothuc/nhantin_tcp/ChatController.java#L234), [ChatController.themNguoi](mailclient/src/mailclient/giaothuc/nhantin_tcp/ChatController.java#L240), [ChatController.roiNhom](mailclient/src/mailclient/giaothuc/nhantin_tcp/ChatController.java#L249) | [ChatSession.taoNhom](mailserver/src/mailserver/giaothuc/nhantin_tcp/ChatSession.java#L117), [ChatSession.tinNhom](mailserver/src/mailserver/giaothuc/nhantin_tcp/ChatSession.java#L139) → [GroupStore.tao](mailserver/src/mailserver/csdl/GroupStore.java#L75) | `GCREATE`, `GADD`, `GLEAVE`, `GMSG` |
| FR12 | Tệp đính kèm | gửi [MimeBuilder.build](mailclient/src/mailclient/giaothuc/guithu_smtp/SmtpClient.java#L84), tải [Pop3Client.taiTep](mailclient/src/mailclient/giaothuc/nhanthu_pop3/Pop3Client.java#L87), qua chat [ChatController.guiTep](mailclient/src/mailclient/giaothuc/nhantin_tcp/ChatController.java#L211) | [Mime.phanTich](mailserver/src/mailserver/csdl/Mime.java#L28), [Pop3Session.attach](mailserver/src/mailserver/giaothuc/nhanthu_pop3/Pop3Session.java#L178) | MIME base64, `ATTACH` |
| FR13 | Chặn gửi ra ngoài domain | báo lỗi ở [SmtpClient.guiThu](mailclient/src/mailclient/giaothuc/guithu_smtp/SmtpClient.java#L22) | [SmtpSession.rcpt](mailserver/src/mailserver/giaothuc/guithu_smtp/SmtpSession.java#L110) | mã `550` |
| FR14 | Quên mật khẩu | [AuthPanel.quenMatKhau](mailclient/src/mailclient/giaothuc/dangnhap_pop3/AuthPanel.java#L97) → [Pop3Client.quenMatKhau](mailclient/src/mailclient/giaothuc/nhanthu_pop3/Pop3Client.java#L119) | [UserStore.datLaiMatKhau](mailserver/src/mailserver/csdl/UserStore.java#L68) | `FORGOT` |
| FR15 | Đổi mật khẩu | [MainFrame.doiMatKhau](mailclient/src/mailclient/ui/MainFrame.java#L158) → [Pop3Client.doiMatKhau](mailclient/src/mailclient/giaothuc/nhanthu_pop3/Pop3Client.java#L122) | [UserStore.doiMatKhau](mailserver/src/mailserver/csdl/UserStore.java#L79) | `CHPASS` |
| FR16 | Dấu sao, tạm ẩn, thùng rác | [MailController.ganSao](mailclient/src/mailclient/giaothuc/nhanthu_pop3/MailController.java#L80), [MailController.tamAn](mailclient/src/mailclient/giaothuc/nhanthu_pop3/MailController.java#L74), [MailController.vaoThungRac](mailclient/src/mailclient/giaothuc/nhanthu_pop3/MailController.java#L64) | [MailStore.ganSao](mailserver/src/mailserver/csdl/MailStore.java#L150), [MailStore.tamAn](mailserver/src/mailserver/csdl/MailStore.java#L155), [MailStore.chuyen](mailserver/src/mailserver/csdl/MailStore.java#L163), [MailStore.khoiPhuc](mailserver/src/mailserver/csdl/MailStore.java#L174) | `XSTAR`, `XSNOOZE`, `XMOVE`, `XRESTORE` |
| **FR17** | **Tìm máy chủ trong LAN** | [AuthPanel.timMayChu](mailclient/src/mailclient/giaothuc/dangnhap_pop3/AuthPanel.java#L104) → [ServerFinder.tim](mailclient/src/mailclient/giaothuc/timmaychu_udp/ServerFinder.java#L17) | [UdpServer.run](mailserver/src/mailserver/giaothuc/timmaychu_udp/UdpServer.java#L23) | UDP `QSMAIL?` |
| **FR18** | **Gọi thoại, gọi video trong nhóm** | [ChatController.goi](mailclient/src/mailclient/giaothuc/nhantin_tcp/ChatController.java#L280), [CallDialog](mailclient/src/mailclient/giaothuc/goi_udp/CallDialog.java#L15), [VoiceClient](mailclient/src/mailclient/giaothuc/goi_udp/VoiceClient.java#L25), [Camera](mailclient/src/mailclient/giaothuc/goi_udp/Camera.java#L14) | [CallHub](mailserver/src/mailserver/giaothuc/goi_udp/CallHub.java#L22), [UdpServer.chuyenCuocGoi](mailserver/src/mailserver/giaothuc/timmaychu_udp/UdpServer.java#L49) | `CALL`, `ACCEPT`, `HANGUP`, `CALLWHO` + UDP (qua Internet: `VOICE`) |
| **FR19** | **Mã hóa TLS** | [Conn.batTls](mailclient/src/mailclient/giaothuc/ketnoi_tcp/Conn.java#L49) → [TlsClient](mailclient/src/mailclient/giaothuc/baomat_tls/TlsClient.java#L18) | [Session.batTls](mailserver/src/mailserver/giaothuc/ketnoi_tcp/Session.java#L92) → [Tls.boc](mailserver/src/mailserver/giaothuc/baomat_tls/Tls.java#L41) | `STARTTLS`, `STLS` |
| **FR20** | **Hẹn giờ gửi** | [ComposePopup.menuHenGio](mailclient/src/mailclient/giaothuc/guithu_smtp/ComposePopup.java#L194) → [SmtpClient.guiThu](mailclient/src/mailclient/giaothuc/guithu_smtp/SmtpClient.java#L22) | [SmtpSession.mail](mailserver/src/mailserver/giaothuc/guithu_smtp/SmtpSession.java#L95), [MailStore.henGio](mailserver/src/mailserver/csdl/MailStore.java#L91), [DelayedSender](mailserver/src/mailserver/giaothuc/guithu_smtp/DelayedSender.java#L14) | `HOLDUNTIL=` |
| **FR21** | **Chỉ tải thư mới (không tải lại hết)** | [Pop3Client.taiThu](mailclient/src/mailclient/giaothuc/nhanthu_pop3/Pop3Client.java#L52) | [Pop3Session.xstate](mailserver/src/mailserver/giaothuc/nhanthu_pop3/Pop3Session.java#L167) | `XSTATE` |
| **FR22** | **Trả lời tất cả, chuyển tiếp** | [MailController.traLoi](mailclient/src/mailclient/giaothuc/nhanthu_pop3/MailController.java#L102), [MailController.chuyenTiep](mailclient/src/mailclient/giaothuc/nhanthu_pop3/MailController.java#L113) | | |
| **FR23** | **Đánh dấu chưa đọc / đọc hết** | [MailPanel.danhDau](mailclient/src/mailclient/giaothuc/nhanthu_pop3/MailPanel.java#L177), [MailPanel.docHet](mailclient/src/mailclient/giaothuc/nhanthu_pop3/MailPanel.java#L182) | | |
| **FR24** | **Nhớ máy chủ + tên, tự nối lại chat** | [AuthPanel.nho](mailclient/src/mailclient/giaothuc/dangnhap_pop3/AuthPanel.java#L149), [ChatController.matKetNoi](mailclient/src/mailclient/giaothuc/nhantin_tcp/ChatController.java#L91) | | |
| **FR25** | **Kết nối khi hai máy khác mạng (qua Internet)** | [Internet.noi](mailclient/src/mailclient/giaothuc/khacmang_internet/Internet.java#L29) | [CongInternet.phucVu](mailserver/src/mailserver/giaothuc/khacmang_internet/CongInternet.java#L36), [VoiceSession](mailserver/src/mailserver/giaothuc/goi_udp/VoiceSession.java#L13) | dòng đầu: `SMTP`, `POP3`, `CHAT`, `VOICE ma` |

Chữ đậm = chức năng mới thêm, chưa có trong báo cáo.

## 4. Thầy hỏi "chỗ nào…", trả lời và mở ngay

| Câu hỏi | Trả lời ngắn | Mở |
|---|---|---|
| Server mở cổng, nhận client ở đâu? | `ServerSocket.bind()` rồi lặp `accept()`; SMTP, POP3, CHAT dùng chung 1 lớp | [TcpServer.run](mailserver/src/mailserver/giaothuc/ketnoi_tcp/TcpServer.java#L41) |
| Nhiều client cùng lúc thì sao? | Mỗi client 1 thread lấy từ `ThreadPoolExecutor`, tối đa 200 | [TcpServer (hàm tạo)](mailserver/src/mailserver/giaothuc/ketnoi_tcp/TcpServer.java#L32) |
| Quá tải thì sao? | Trả lời câu "bận" đúng giao thức rồi đóng, server không treo | [TcpServer.reject](mailserver/src/mailserver/giaothuc/ketnoi_tcp/TcpServer.java#L62) |
| 1 phiên làm việc chạy thế nào? | Đọc 1 dòng, tách `LENH tham so`, gọi `xuLy()`, gửi trả lời; hết phiên thì `finally` dọn dẹp | [Session.run](mailserver/src/mailserver/giaothuc/ketnoi_tcp/Session.java#L57) |
| Client gửi, nhận qua socket ở đâu? | Mỗi lệnh 1 dòng UTF-8, kết thúc `\r\n` | [Conn.gui](mailclient/src/mailclient/giaothuc/ketnoi_tcp/Conn.java#L57), [Conn.doc](mailclient/src/mailclient/giaothuc/ketnoi_tcp/Conn.java#L73) |
| Chống treo khi mạng chậm? | Client: chờ kết nối 5 giây, chờ trả lời 10 giây; server: im lặng 5 phút thì ngắt | [Config (client)](mailclient/src/mailclient/Config.java#L24), [Config (server)](mailserver/src/mailserver/Config.java#L46) |
| Vì sao giao diện không bị đơ? | Gọi mạng ở luồng nền bằng `SwingWorker`, xong mới cập nhật giao diện | [MainFrame.chayNen](mailclient/src/mailclient/ui/MainFrame.java#L72) |
| Đồng bộ giữa các thread ở đâu? | `synchronized gui()` vì thread khác cũng gửi vào phiên này; danh sách online là `ConcurrentHashMap` | [Session.gui](mailserver/src/mailserver/giaothuc/ketnoi_tcp/Session.java#L101), [ChatHub](mailserver/src/mailserver/giaothuc/nhantin_tcp/ChatHub.java#L11) |
| UDP dùng ở đâu, vì sao? | Tìm máy chủ (cần broadcast) và tiếng, hình cuộc gọi (cần nhanh, mất vài gói không sao). Thư, tin nhắn dùng TCP vì không được mất. Client ở mạng khác thì tiếng nói cũng đi bằng TCP | [UdpServer.run](mailserver/src/mailserver/giaothuc/timmaychu_udp/UdpServer.java#L23), [VoiceClient](mailclient/src/mailclient/giaothuc/goi_udp/VoiceClient.java#L25) |
| Broadcast ở đâu? | `setBroadcast(true)`, gửi tới địa chỉ broadcast của từng card mạng | [ServerFinder.tim](mailclient/src/mailclient/giaothuc/timmaychu_udp/ServerFinder.java#L17) |
| Dòng chỉ có dấu `.` trong nội dung thư? | Dot-stuffing: gửi thêm 1 dấu chấm, bên nhận bỏ đi | [Conn.guiNhieuDong](mailclient/src/mailclient/giaothuc/ketnoi_tcp/Conn.java#L65), [SmtpSession.nhanThu](mailserver/src/mailserver/giaothuc/guithu_smtp/SmtpSession.java#L158), [Session.guiNhieuDong](mailserver/src/mailserver/giaothuc/ketnoi_tcp/Session.java#L108), [Conn.hoiNhieuDong](mailclient/src/mailclient/giaothuc/ketnoi_tcp/Conn.java#L93) |
| 3 trạng thái của POP3? | AUTHORIZATION → TRANSACTION → UPDATE | [Pop3Session.xuLy](mailserver/src/mailserver/giaothuc/nhanthu_pop3/Pop3Session.java#L47) |
| `DELE` xong sao thư vẫn còn? | Mới chỉ đánh dấu, `QUIT` đúng cách mới xóa thật; rớt mạng thì thư không mất | [Pop3Session.quit](mailserver/src/mailserver/giaothuc/nhanthu_pop3/Pop3Session.java#L189) |
| 2 máy mở cùng 1 hộp thư? | Hộp thư bị khóa bằng tập `LOCKED`, máy sau nhận `[IN-USE]` và tự thử lại tối đa 10 giây | [Pop3Session.pass](mailserver/src/mailserver/giaothuc/nhanthu_pop3/Pop3Session.java#L91), [Pop3Client.dangNhap](mailclient/src/mailclient/giaothuc/nhanthu_pop3/Pop3Client.java#L22) |
| Mật khẩu lưu thế nào? | PBKDF2-HMAC-SHA256, 10.000 vòng, salt riêng từng người; không lưu mật khẩu thô | [UserStore.bam](mailserver/src/mailserver/csdl/UserStore.java#L59) |
| Chống SQL injection? | Tham số luôn đi qua dấu `?` của `PreparedStatement` | [Database.chay](mailserver/src/mailserver/csdl/Database.java#L85) |
| Gửi cho 3 người mà lỗi giữa chừng? | Cả lượt gửi nằm trong 1 giao dịch, lỗi thì rollback hết | [Database.giaoDich](mailserver/src/mailserver/csdl/Database.java#L66), [MailStore.guiThu](mailserver/src/mailserver/csdl/MailStore.java#L69) |
| Chống mạo danh người gửi? | `MAIL FROM` phải trùng tài khoản đã `AUTH`, không thì mã 553 | [SmtpSession.mail](mailserver/src/mailserver/giaothuc/guithu_smtp/SmtpSession.java#L95) |
| Bcc giấu thế nào? | Bcc chỉ nằm ở `RCPT TO`, không ghi vào header; bản lưu cho người nhận bỏ Bcc | [MimeBuilder.build](mailclient/src/mailclient/giaothuc/guithu_smtp/SmtpClient.java#L84), [MailStore.deliver](mailserver/src/mailserver/csdl/MailStore.java#L77) |
| Tệp đính kèm gửi thế nào? | MIME `multipart/mixed`, tệp đổi sang base64, mỗi dòng 76 ký tự | [MimeBuilder.build](mailclient/src/mailclient/giaothuc/guithu_smtp/SmtpClient.java#L84), [Mime.phanTich](mailserver/src/mailserver/csdl/Mime.java#L28) |
| Nhắn cho người đang offline? | Lưu vào CSDL (`delivered = 0`), lúc họ đăng nhập thì giao | [ChatSession.login](mailserver/src/mailserver/giaothuc/nhantin_tcp/ChatSession.java#L78), [ChatStore.layTinCho](mailserver/src/mailserver/csdl/ChatStore.java#L38) |
| Rớt mạng thì chat biết bằng cách nào? | 30 giây gửi `PING` 1 lần, 90 giây không nghe gì là mất mạng; 5 giây sau tự nối lại | [ChatClient](mailclient/src/mailclient/giaothuc/nhantin_tcp/ChatClient.java#L17), [ChatController.matKetNoi](mailclient/src/mailclient/giaothuc/nhantin_tcp/ChatController.java#L91) |
| Đăng nhập cùng tài khoản ở 2 máy? | Phiên chat cũ nhận `KICK` và không tự nối lại (nếu không 2 máy sẽ đá nhau mãi) | [ChatHub.register](mailserver/src/mailserver/giaothuc/nhantin_tcp/ChatHub.java#L17) |
| TLS làm thế nào? | Đang nói chuyện thường, gửi `STARTTLS`, hai bên bắt tay rồi bọc lại socket cũ. Chứng chỉ tự ký, client nhớ dấu vân tay như SSH. Qua Internet thì mã hóa ngay từ đầu, chứng chỉ thật, Java tự kiểm tra đúng tên miền | [Session.batTls](mailserver/src/mailserver/giaothuc/ketnoi_tcp/Session.java#L92), [TlsClient.checkServerTrusted](mailclient/src/mailclient/giaothuc/baomat_tls/TlsClient.java#L37), [Internet.vaoCua](mailclient/src/mailclient/giaothuc/khacmang_internet/Internet.java#L45) |
| Gọi thoại, gọi video đi qua đâu? | Báo hiệu qua TCP (kênh chat), tiếng và hình qua UDP; server chỉ chuyển tiếp khi đúng mã 64 bit | [CallHub.vao](mailserver/src/mailserver/giaothuc/goi_udp/CallHub.java#L55), [CallHub.chuyen](mailserver/src/mailserver/giaothuc/goi_udp/CallHub.java#L94) |
| Một ảnh video lớn hơn 1 gói UDP thì sao? | Chia ảnh JPEG thành các mảnh 1200 byte có đánh số; bên nhận đủ mảnh mới ghép lại, thiếu thì bỏ ảnh đó và chờ ảnh sau | [VoiceClient.guiHinh](mailclient/src/mailclient/giaothuc/goi_udp/VoiceClient.java#L105), [VoiceClient.ghepHinh](mailclient/src/mailclient/giaothuc/goi_udp/VoiceClient.java#L152) |
| Nhiều người nói cùng lúc thì trộn tiếng ở đâu? | Server không trộn, chỉ gửi kèm tên người nói. Client mở cho mỗi người một loa, hệ điều hành tự trộn | [VoiceClient.phat](mailclient/src/mailclient/giaothuc/goi_udp/VoiceClient.java#L134) |
| Java lấy hình webcam bằng gì? | Java không có sẵn, nên chạy chương trình `ffmpeg` và đọc các ảnh JPEG từ stdout của nó | [Camera](mailclient/src/mailclient/giaothuc/goi_udp/Camera.java#L14) |
| Trong máy ảo VMware giao diện bị cắt cụt là vì sao? | Card màn hình ảo vẽ thiếu các ô 32 × 32 khi Java dùng XRender; tắt XRender thì Java tự vẽ bằng CPU | [MailClient.main](mailclient/src/mailclient/MailClient.java#L10) |
| Hai máy ở hai mạng khác nhau có dùng được không? | Được. Máy server nằm sau NAT nên bên ngoài không gọi thẳng vào được. Tailscale Funnel giữ sẵn 1 đường từ máy server ra ngoài và cấp 1 tên miền công khai; client gõ tên miền đó thì nối TLS tới cổng 443, đường hầm chuyển về cổng 5002 của server. Client gõ IP thì vẫn nối thẳng như trong LAN | [Internet.noi](mailclient/src/mailclient/giaothuc/khacmang_internet/Internet.java#L29), [CongInternet](mailserver/src/mailserver/giaothuc/khacmang_internet/CongInternet.java#L26) |
| Chỉ 1 cổng mà sao chạy được cả thư, chat và gọi? | Dòng đầu client gửi là tên dịch vụ; server đọc rồi giao socket cho đúng loại phiên, sau đó giao thức y như trong LAN | [CongInternet.phucVu](mailserver/src/mailserver/giaothuc/khacmang_internet/CongInternet.java#L36) |
| Hai client có nối thẳng với nhau không? | Không, mọi thứ đi qua server (mô hình client-server). Vì vậy chỉ máy server cần địa chỉ công khai | [ChatHub.sendTo](mailserver/src/mailserver/giaothuc/nhantin_tcp/ChatHub.java#L33), [CallHub.chuyen](mailserver/src/mailserver/giaothuc/goi_udp/CallHub.java#L94) |
| Sao tiếng gọi qua Internet lại dùng TCP? | Đường hầm chỉ chuyển TCP. TCP mất gói thì phải chờ gửi lại nên tiếng dễ trễ dần; hàng đợi chỉ giữ 60 gói, đầy nửa thì bỏ hình, đầy hẳn thì bỏ gói cũ nhất | [VoiceSession.xepHang](mailserver/src/mailserver/giaothuc/goi_udp/VoiceSession.java#L42) |
| Server ở xa, mỗi lần hỏi đáp mất 0,2 giây, sao tải thư vẫn nhanh? | Gửi liền 50 lệnh `RETR` rồi mới đọc 50 trả lời (pipelining), không chờ từng thư một | [Conn.hoiLienTiep](mailclient/src/mailclient/giaothuc/ketnoi_tcp/Conn.java#L107) |
| Qua đường hầm thì server có biết IP thật của client không? | Có. Socket chỉ thấy `127.0.0.1`, nhưng đường hầm chèn dòng `PROXY TCP4 <IP thật>` ở đầu | [Session.tuInternet](mailserver/src/mailserver/giaothuc/ketnoi_tcp/Session.java#L42) |
| Client chạy trên Linux có phải viết lại không? | Không. Java chạy trên máy ảo JVM nên cùng 1 file `qsmail-client.jar` chạy trên cả Windows và Linux. Chỉ khác ở emoji: phông màu của Linux thì Java không vẽ được, app hiện tên hình thay vào | [Theme.thayEmoji](mailclient/src/mailclient/ui/DoDungChung.java#L90), [Theme.veDuoc](mailclient/src/mailclient/ui/DoDungChung.java#L84) |
| Mở ra Internet có an toàn không? | Cổng 5002 chỉ nghe trong máy nên bắt buộc đi qua đường hầm có TLS; 10 giây không gửi đúng tên dịch vụ thì đóng; lệnh `FORGOT` từ Internet bị từ chối. Không dùng thì tắt server | [CongInternet.noiNghe](mailserver/src/mailserver/giaothuc/khacmang_internet/CongInternet.java#L32), [Pop3Session.truocDangNhap](mailserver/src/mailserver/giaothuc/nhanthu_pop3/Pop3Session.java#L71) |
| Mỗi câu SQL có mở kết nối mới không? | Không. Chạy xong thì kết nối được cất vào hàng đợi `RANH` (giữ tối đa 20 cái) cho câu sau dùng lại, gọi là connection pool, vì đăng nhập SQL Server mỗi lần mất khoảng 0,3 giây. Kết nối gặp lỗi thì đóng hẳn; kết nối đã chết (SQL Server vừa khởi động lại) thì mở cái mới | [Database.voiKetNoi](mailserver/src/mailserver/csdl/Database.java#L98), [Database.layKetNoi](mailserver/src/mailserver/csdl/Database.java#L114) |
| Các bảng CSDL tạo ở đâu? | Tự tạo lúc khởi động, chạy lại nhiều lần vẫn an toàn | [Database.init](mailserver/src/mailserver/csdl/Database.java#L180) |
| Chế độ tự test không cần SQL Server là sao? | Server chính luôn dùng SQL Server. Chạy với tham số `-Dtest` thì cùng code đó dùng H2, một hệ quản trị CSDL nằm trong 1 file `.jar`, chạy ngay trong server. Đổi được vì mọi câu SQL đều đi qua `Database`; cổng cộng thêm 10000 và chỉ nghe `127.0.0.1` nên không lẫn với server chính | [Config.TEST](mailserver/src/mailserver/Config.java#L21), [CsdlTest](mailserver/src/mailserver/csdl/CsdlTest.java#L14), [Database.ketNoi](mailserver/src/mailserver/csdl/Database.java#L124) |

## 5. Đi theo 1 thao tác từ đầu tới cuối

**Gửi 1 lá thư**
1. [ComposePopup.gui](mailclient/src/mailclient/giaothuc/guithu_smtp/ComposePopup.java#L165): gom các ô nhập thành 1 `Draft` → [MailController.gui](mailclient/src/mailclient/giaothuc/nhanthu_pop3/MailController.java#L136): chạy ở luồng nền
2. [SmtpClient.guiThu](mailclient/src/mailclient/giaothuc/guithu_smtp/SmtpClient.java#L22): mở TCP tới cổng 2525 (khác mạng thì qua [Internet.noi](mailclient/src/mailclient/giaothuc/khacmang_internet/Internet.java#L29)), gửi `EHLO`, `AUTH PLAIN`, `MAIL FROM`, `RCPT TO`, `DATA`; nội dung do [MimeBuilder.build](mailclient/src/mailclient/giaothuc/guithu_smtp/SmtpClient.java#L84) dựng
3. Server: [TcpServer.run](mailserver/src/mailserver/giaothuc/ketnoi_tcp/TcpServer.java#L41) nhận kết nối → [Session.run](mailserver/src/mailserver/giaothuc/ketnoi_tcp/Session.java#L57) đọc từng lệnh → [SmtpSession.xuLy](mailserver/src/mailserver/giaothuc/guithu_smtp/SmtpSession.java#L49) chọn hàm
4. [SmtpSession.data](mailserver/src/mailserver/giaothuc/guithu_smtp/SmtpSession.java#L122) → [SmtpSession.nhanThu](mailserver/src/mailserver/giaothuc/guithu_smtp/SmtpSession.java#L158) đọc tới dòng `.` → [Mime.phanTich](mailserver/src/mailserver/csdl/Mime.java#L28) tách chữ và tệp
5. [MailStore.guiThu](mailserver/src/mailserver/csdl/MailStore.java#L69): lưu vào SQL Server trong 1 giao dịch (mỗi người nhận 1 bản + 1 bản "Đã gửi")
6. [ChatHub.baoThuMoi](mailserver/src/mailserver/giaothuc/nhantin_tcp/ChatHub.java#L50): đẩy `NEWMAIL` cho người nhận đang online → client họ gọi [MailController.taiLai](mailclient/src/mailclient/giaothuc/nhanthu_pop3/MailController.java#L37)

**Tải hộp thư**
1. [Pop3Client.taiThu](mailclient/src/mailclient/giaothuc/nhanthu_pop3/Pop3Client.java#L52): `USER`, `PASS`, `LIST`, `UIDL`, `XSTATE`, rồi `RETR` những thư chưa có, cuối cùng `QUIT`
2. Server: [Pop3Session.pass](mailserver/src/mailserver/giaothuc/nhanthu_pop3/Pop3Session.java#L91) khóa hộp thư và chụp danh sách bằng [MailStore.list](mailserver/src/mailserver/csdl/MailStore.java#L108); `RETR` trả về [Mail.render](mailserver/src/mailserver/csdl/MailStore.java#L30)
3. Client: [Mail.parse](mailclient/src/mailclient/DuLieu.java#L66) tách header, nội dung → [MailPanel.hienThu](mailclient/src/mailclient/giaothuc/nhanthu_pop3/MailPanel.java#L112) → [MailPanel.veLai](mailclient/src/mailclient/giaothuc/nhanthu_pop3/MailPanel.java#L127) lọc theo thư mục → [MailRow](mailclient/src/mailclient/giaothuc/nhanthu_pop3/MailPanel.java#L248) vẽ từng dòng

**Nhắn 1 tin**
1. [ChatPanel.gui](mailclient/src/mailclient/giaothuc/nhantin_tcp/ChatPanel.java#L201) → [ChatController.guiTin](mailclient/src/mailclient/giaothuc/nhantin_tcp/ChatController.java#L205) → [ChatClient.gui](mailclient/src/mailclient/giaothuc/nhantin_tcp/ChatClient.java#L51) (luồng `chat-gui`) gửi `MSG ban xin chao`
2. Server: [ChatSession.tinRieng](mailserver/src/mailserver/giaothuc/nhantin_tcp/ChatSession.java#L96) lưu CSDL, gửi cho cả 2 bên bằng [ChatHub.sendTo](mailserver/src/mailserver/giaothuc/nhantin_tcp/ChatHub.java#L33)
3. Bên nhận: [ChatClient.docMai](mailclient/src/mailclient/giaothuc/nhantin_tcp/ChatClient.java#L58) (luồng `chat-doc`) → [ChatController.xuLy](mailclient/src/mailclient/giaothuc/nhantin_tcp/ChatController.java#L109) → [ChatController.nhanTin](mailclient/src/mailclient/giaothuc/nhantin_tcp/ChatController.java#L124) → [ChatBubble.tao](mailclient/src/mailclient/giaothuc/nhantin_tcp/ChatBubble.java#L25) vẽ bong bóng

**Gọi nhóm (thoại hoặc video)**
1. A bấm nút gọi trong nhóm: [ChatController.goi](mailclient/src/mailclient/giaothuc/nhantin_tcp/ChatController.java#L280) gửi `CALL id VIDEO` → [CallHub.goi](mailserver/src/mailserver/giaothuc/goi_udp/CallHub.java#L45) → các thành viên đang online nhận `CALL id a VIDEO`, hiện [CallDialog](mailclient/src/mailclient/giaothuc/goi_udp/CallDialog.java#L15). Nhóm đang có cuộc gọi thì A vào luôn cuộc đó
2. B bấm Nghe: `ACCEPT id` → [CallHub.vao](mailserver/src/mailserver/giaothuc/goi_udp/CallHub.java#L55) → B nhận `CALLOK id ma` → [ChatController.noiMay](mailclient/src/mailclient/giaothuc/nhantin_tcp/ChatController.java#L296); mọi người trong cuộc gọi nhận `CALLWHO id a,b` → [CallDialog.datNguoi](mailclient/src/mailclient/giaothuc/goi_udp/CallDialog.java#L84) xếp lại các ô
3. [VoiceClient.guiTiengMai](mailclient/src/mailclient/giaothuc/goi_udp/VoiceClient.java#L80) đọc micro, [Camera](mailclient/src/mailclient/giaothuc/goi_udp/Camera.java#L14) → [VoiceClient.guiHinh](mailclient/src/mailclient/giaothuc/goi_udp/VoiceClient.java#L105) gửi hình, đều qua UDP → [UdpServer.chuyenCuocGoi](mailserver/src/mailserver/giaothuc/timmaychu_udp/UdpServer.java#L49) → [CallHub.chuyen](mailserver/src/mailserver/giaothuc/goi_udp/CallHub.java#L94) gửi cho những người khác → [VoiceClient.nhan](mailclient/src/mailclient/giaothuc/goi_udp/VoiceClient.java#L120). Client ở mạng khác gửi TCP → [VoiceSession.run](mailserver/src/mailserver/giaothuc/goi_udp/VoiceSession.java#L26)
4. Cúp máy, từ chối hay rớt mạng: [CallHub.roi](mailserver/src/mailserver/giaothuc/goi_udp/CallHub.java#L69) → người còn lại nhận `CALLWHO` mới; chỉ còn 1 người và không chờ ai nữa thì cả nhóm nhận `CALLEND`

**Client ở mạng khác kết nối vào**
1. [Conn (hàm tạo)](mailclient/src/mailclient/giaothuc/ketnoi_tcp/Conn.java#L22) hỏi [Internet.la](mailclient/src/mailclient/giaothuc/khacmang_internet/Internet.java#L22): địa chỉ có chữ sau dấu chấm là tên miền, không phải IP
2. [Internet.noi](mailclient/src/mailclient/giaothuc/khacmang_internet/Internet.java#L29) chọn 1 trong các IP của tên miền → [Internet.vaoCua](mailclient/src/mailclient/giaothuc/khacmang_internet/Internet.java#L45) nối tới cổng 443, bắt tay TLS, gửi 1 dòng tên dịch vụ, ví dụ `POP3`
3. Tailscale chuyển kết nối về `127.0.0.1:5002` của máy server → [CongInternet.phucVu](mailserver/src/mailserver/giaothuc/khacmang_internet/CongInternet.java#L36) đọc dòng `PROXY` (IP thật) và dòng `POP3`, tạo `Pop3Session`
4. Từ đây chạy như trong LAN: [Session.run](mailserver/src/mailserver/giaothuc/ketnoi_tcp/Session.java#L57) → [Pop3Session.xuLy](mailserver/src/mailserver/giaothuc/nhanthu_pop3/Pop3Session.java#L47)

## 6. Thầy bảo sửa tại chỗ thì sửa ở đâu

Các đoạn dưới đây đã được chạy thử, chép vào là chạy.

| Yêu cầu | Sửa |
|---|---|
| Đổi cổng | Không cần sửa code: thêm `"vmArgs": "-Dsmtp.port=25"` vào cả **1. MailServer** và **2. MailClient** trong `.vscode/launch.json`. Hoặc sửa số trong [Config (server)](mailserver/src/mailserver/Config.java#L26) **và** [Config (client)](mailclient/src/mailclient/Config.java#L15) |
| Đổi số client tối đa | [SO_CLIENT_TOI_DA](mailserver/src/mailserver/Config.java#L42). Để thử: đặt bằng 1, mở 2 cửa sổ `telnet 127.0.0.1 1100`, cửa sổ thứ hai bị từ chối |
| Đổi giới hạn tệp đính kèm | [TEP_TOI_DA](mailserver/src/mailserver/Config.java#L44) (server) **và** [TEP_THU_TOI_DA](mailclient/src/mailclient/Config.java#L28) (client); `DU_LIEU_TOI_DA` phải lớn hơn khoảng 1,4 lần vì base64 làm tệp phình ra |
| Đổi mật khẩu cấp lại `Admin123` | [MAT_KHAU_CAP_LAI](mailserver/src/mailserver/csdl/UserStore.java#L18) |
| Đổi màu, cỡ chữ | Các hằng số đầu file [Theme](mailclient/src/mailclient/ui/DoDungChung.java#L49) |
| Đổi thời gian quét thư hẹn giờ | Số `5000` (mili giây) trong [DelayedSender.run](mailserver/src/mailserver/giaothuc/guithu_smtp/DelayedSender.java#L16) |
| Cho gửi ra domain khác | Điều kiện `aCong >= 0 && …` trong [SmtpSession.rcpt](mailserver/src/mailserver/giaothuc/guithu_smtp/SmtpSession.java#L110) |

**Thêm 1 lệnh SMTP** `TIME`: thêm 1 dòng vào `switch` của [SmtpSession.xuLy](mailserver/src/mailserver/giaothuc/guithu_smtp/SmtpSession.java#L49)
```java
case "TIME" -> "250 " + java.time.LocalTime.now();
```

**Thêm 1 lệnh POP3** `TIME` (dùng sau khi đăng nhập): thêm vào `switch` của [Pop3Session.trongHopThu](mailserver/src/mailserver/giaothuc/nhanthu_pop3/Pop3Session.java#L106)
```java
case "TIME" -> "+OK " + java.time.LocalTime.now();
```

**Thêm 1 lệnh chat** `TIME`: server thêm vào [ChatSession.xuLy](mailserver/src/mailserver/giaothuc/nhantin_tcp/ChatSession.java#L54), client nhận ở [ChatController.xuLy](mailclient/src/mailclient/giaothuc/nhantin_tcp/ChatController.java#L109), client gửi bằng `gui("TIME")`
```java
case "TIME":     return "TIME " + java.time.LocalTime.now();        // server: ChatSession
```
```java
case "TIME" -> khung.thongBao("Giờ của server: " + thamSo);         // client: ChatController
```

**Thêm 1 thư mục** (ví dụ "Có tệp đính kèm"): thêm 1 dòng vào `enum ThuMuc` ở đầu [MailPanel](mailclient/src/mailclient/giaothuc/nhanthu_pop3/MailPanel.java#L21), trước dòng `THUNG_RAC`
```java
CO_TEP("Có tệp đính kèm", Icons.ATTACH, "Chưa có thư nào có tệp", m -> !m.tep.isEmpty() && !m.isTrash()),
```

**Thêm 1 nút ở cửa sổ soạn thư**: thêm 1 dòng vào [ComposePopup.thanhCongCu](mailclient/src/mailclient/giaothuc/guithu_smtp/ComposePopup.java#L79), trước `nut[1]);`
```java
nut(Icons.CLOCK, "Chèn giờ hiện tại", () -> chen(java.time.LocalTime.now().toString())),
```

**Thêm 1 mục vào menu chuột phải của thư**: thêm vào [MailPanel.menuDong](mailclient/src/mailclient/giaothuc/nhanthu_pop3/MailPanel.java#L214), trước dòng `menu.muc(m.isTrash() …`
```java
menu.muc("Xem dung lượng", () -> khung.thongBao("Thư này nặng " + Mail.coChu(m.kichThuoc)));
```

**Thêm 1 cột vào bảng `mails`**: thêm vào [Database.init](mailserver/src/mailserver/csdl/Database.java#L180) (cạnh các dòng `themCot` có sẵn), rồi ghi cột đó trong [MailStore.luu](mailserver/src/mailserver/csdl/MailStore.java#L95) và đọc trong [MailStore.docThu](mailserver/src/mailserver/csdl/MailStore.java#L119)
```java
themCot("mails", "uu_tien", "INT NOT NULL DEFAULT 0");
```

## 7. Tên cũ → tên mới

Tên lớp cũ được giữ nguyên, mỗi lớp 1 file cùng tên. Báo cáo ghi `SmtpSession.java` thì bấm `Ctrl+P` gõ `SmtpSession`. Những hàm báo cáo có nhắc cũng giữ nguyên: `init, run, reject, register, authenticate, exists, idOf, allUsernames, importLegacyIfEmpty, ensureDefaultMailboxes, deliver, deliverSentCopy, list, delete, render, size, parse, isSent`.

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
