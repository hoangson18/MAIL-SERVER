# QSMAIL — Mail Client/Server (SMTP + POP3 + Chat + UDP), Java + SQL Server

Đồ án Lập trình mạng, viết bằng Java thuần (không dùng framework). Gồm 2 phần:

```
mailserver/   Server: SMTP, POP3, Chat (TCP) + tìm máy chủ, gọi thoại, gọi video nhóm (UDP). Lưu dữ liệu ở SQL Server qua JDBC
mailclient/   Client: giao diện Swing (Đăng nhập → Thư | Chat | Nhóm)
```

| Dịch vụ | Cổng | Giao thức |
|---|---|---|
| SMTP (gửi thư) | TCP 2525 | RFC 5321 + `STARTTLS`, hẹn giờ gửi, lưu nháp |
| POP3 (nhận thư) | TCP 1100 | RFC 1939 + `STLS`, đăng ký, sao, tạm ẩn, thùng rác |
| Chat, báo thư mới, báo hiệu cuộc gọi | TCP 5000 | tự thiết kế, mỗi dòng 1 lệnh |
| Tìm máy chủ, tiếng và hình cuộc gọi | UDP 5001 | tự thiết kế |
| Cổng chung cho client ở mạng khác | TCP 5002 | dòng đầu là tên dịch vụ, sau đó như trên (mục 5) |

> **Đi thi hoặc cần tìm code nằm ở đâu: mở [TRA_CUU_DI_THI.md](TRA_CUU_DI_THI.md).**

---

## 1. Chạy

Chạy hẳn trong VS Code, không phải bấm file nào khác. Cần tiện ích **Extension Pack for Java** và **JDK 17 trở lên**. Riêng máy làm server chính cần thêm **SQL Server Express** (xem mục 2, chỉ làm 1 lần). Máy chỉ để test thì không cần, xem mục 1.1.

1. **File → Open Folder**, chọn đúng thư mục `mail-project`. VS Code hỏi có tin tác giả của thư mục không thì chọn **Yes**. Lần đầu phải nạp dự án nên hơi lâu.

   Máy chưa có code thì bấm `Ctrl+Shift+P`, chọn **Git: Clone**, dán địa chỉ kho GitHub này, chọn chỗ lưu rồi bấm **Open**. Thư mục tải về tên là `MAIL-SERVER`, dùng y như `mail-project`.
2. Bấm `Ctrl+Shift+D`, chọn ở ô phía trên rồi bấm ▷:

   | Chọn | Kết quả |
   |---|---|
   | **1. MailServer** | chạy server; chờ dòng `=== Mail Server dang chay ===` ở tab TERMINAL |
   | **2. MailClient** | mở một cửa sổ client; bấm ▷ lần nữa thì có thêm một cửa sổ |
   | **3. Mở 5 MailClient** | mở 5 cửa sổ cùng lúc để thử nhiều người trên một máy |
   | **4. Tự test trên 1 máy** | chạy server test rồi tự mở 3 client, không cần SQL Server (mục 1.1) |
   | **5. Thêm 1 client test** | mở thêm một cửa sổ nối vào server test ở mục 4 |

   Cũng có thể mở file `MailServer.java` hoặc `MailClient.java` rồi bấm ▷ (*Run Java*) ở góc trên bên phải.
3. Ở màn hình đăng nhập: cùng máy thì để `127.0.0.1`; khác máy thì xem mục 3.

Đừng xóa `.project` và `.classpath`: nhờ hai file này VS Code mới biết code nằm trong `mailserver/src` và `mailclient/src`.

Máy không có VS Code thì bấm đúp `chay-server.bat` và `chay-client.bat`.

Lần chạy đầu, server tự tạo CSDL, các bảng, chứng chỉ TLS (`mailserver/qsmail.p12`) và nạp tài khoản mẫu trong `mailserver/users.txt`.

Đổi cổng không cần sửa code: thêm dòng dưới đây vào cả **1. MailServer** và **2. MailClient** trong `.vscode/launch.json` (chạy bằng `.bat` thì viết `-Dsmtp.port=25 -Dpop3.port=110` sau tên file):

```json
"vmArgs": "-Dsmtp.port=25 -Dpop3.port=110"
```

### 1.1 Tự test đủ chức năng trên một máy

Dùng cho máy không có SQL Server, hoặc khi muốn thử thoải mái mà không đụng tới dữ liệu thật. Máy server chính không cần bật, cũng không cần Internet.

1. `Ctrl+Shift+D`, chọn **4. Tự test trên 1 máy**, bấm ▷. Server test chạy xong thì 3 cửa sổ client tự mở, tiêu đề có chữ **TEST**.
2. Tài khoản `an`, `binh`, `cuong` (mật khẩu `1234`) đã điền sẵn mỗi cửa sổ một người, chỉ việc bấm **Đăng nhập**.
3. Cần thêm người, hoặc lỡ đóng một cửa sổ: chạy **5. Thêm 1 client test**, gõ tên rồi bấm **Đăng nhập** hoặc **Tạo tài khoản**.
4. Test xong: đóng các cửa sổ client, bấm nút vuông đỏ trên thanh công cụ (`Shift+F5`) để tắt server test.

| Muốn thử | Làm |
|---|---|
| Thư | `an` gửi cho `binh`, Cc `cuong`, kèm tệp; rồi trả lời, chuyển tiếp, lưu nháp, gắn sao, tạm ẩn, hẹn giờ gửi, thùng rác |
| Chat, nhóm | nhắn riêng, nhắn chung, gửi tệp, tạo nhóm 3 người |
| Tin nhắn cho người đang offline | đóng cửa sổ của `binh`, `an` nhắn cho `binh`, rồi mở lại `binh` bằng mục 5 |
| Gọi thoại, gọi video (trong **Nhóm**) | webcam thường chỉ cho một cửa sổ dùng một lúc, cửa sổ kia hiện ảnh đại diện; các cửa sổ dùng chung một micro và loa nên dễ bị hú: đeo tai nghe hoặc bấm **Tắt mic** ở một bên |
| Tạo tài khoản, quên và đổi mật khẩu, TLS, **Tìm máy chủ** | ở màn hình đăng nhập (đổi mật khẩu: bấm vào ảnh đại diện) |

Phần duy nhất không thử được theo cách này là đường đi qua Internet (mục 3.1). Muốn thử phần đó thì nối vào server chính: chạy **2. MailClient** và gõ tên miền của nó.

Chế độ test khác bản chính ở 3 chỗ, nhờ vậy hai bên không lẫn vào nhau và chạy cùng lúc trên một máy cũng được:

| | Bản chính | Chế độ test (`-Dtest`) |
|---|---|---|
| Dữ liệu | SQL Server, CSDL `MailDB` | [H2](https://h2database.com), thư viện mã nguồn mở chỉ gồm một file `.jar`, chạy ngay trong server; dữ liệu ở `mailserver/dulieu-test`, xóa thư mục này là làm lại từ đầu |
| Cổng | 2525, 1100, 5000, 5001, 5002 | cộng thêm 10000: 12525, 11100, 15000, 15001, 15002 |
| Ai nối vào được | mọi máy trong mạng, và Internet nếu bật | chỉ chính máy đó (`127.0.0.1`) |

### 1.2 Camera cho gọi video

Java không đọc được webcam nên client nhờ chương trình `ffmpeg`. Máy nào muốn **bật camera** thì cài một lần; không cài vẫn gọi, nghe và xem hình của người khác được.

- Ubuntu: `sudo apt install ffmpeg`
- Windows: `winget install Gyan.FFmpeg`, rồi mở lại VS Code
- Máy ảo VMware: chọn **VM → Removable Devices → (tên webcam) → Connect** để đưa webcam vào máy ảo. Thử bằng `ls /dev/video0`.

### 1.3 App vẫn như cũ sau khi chép code mới, hoặc báo `Could not find or load main class`

VS Code có thể vẫn chạy bản đã biên dịch từ trước. Đóng hết client và server, bấm `Ctrl+Shift+P`, chọn **Java: Clean Java Language Server Workspace**, bấm **Reload and delete** (có bản ghi **Restart and delete**), chờ góc dưới hiện **Java: Ready** rồi chạy lại.

Nếu góc dưới đứng mãi ở **Java: Lightweight Mode**: bấm `Ctrl+Shift+P`, chọn **Developer: Reload Window**.

Chép code sang máy khác (kể cả máy ảo): xóa hai thư mục cũ `mailclient/src` và `mailserver/src` ở máy đó trước rồi mới chép, để không lẫn file cũ với file mới.

---

## 2. Cài đặt SQL Server

Chỉ làm trên máy chạy server chính. Máy chỉ để test thì dùng mục 1.1, bỏ qua phần này.

**Cách nhanh:** đăng nhập Windows bằng tài khoản đã cài SQL Server, bấm đúp `mailserver/cai-dat-csdl.bat`. Script tạo CSDL `MailDB` và tài khoản SQL `mailapp` (mật khẩu ngẫu nhiên, chỉ có quyền trong `MailDB`), rồi ghi vào `mailserver/cauhinh.properties`.

**Dùng tài khoản có sẵn** (ví dụ `sa`): tự tạo file `mailserver/cauhinh.properties`, không phải sửa code:

```properties
db.user=sa
db.pass=mat_khau_cua_ban
# Chi can khi khac mac dinh:
# db.host=localhost\SQLEXPRESS
# db.name=MailDB
```

File này là của riêng từng máy và không được đưa lên git. Không có file thì server dùng giá trị mặc định trong `mailserver/.../Config.java`.

SQL Server phải bật *Mixed Mode* (cho đăng nhập bằng tài khoản SQL) và giao thức TCP/IP. **Không** cần bật dịch vụ SQL Browser: server tự đọc số cổng trong Registry.

| Server báo lỗi | Nguyên nhân, cách xử lý |
|---|---|
| `Login failed for user 'sa'` | Sai mật khẩu hoặc tài khoản `sa` đang bị khóa. Chạy `cai-dat-csdl.bat` |
| `The TCP/IP connection to the host ... has failed` | SQL Server chưa chạy, hoặc chưa bật TCP/IP trong *SQL Server Configuration Manager* |
| `Khong thay driver JDBC` | Thiếu file `mailserver/lib/mssql-jdbc-12.8.1.jre11.jar` (server test thì cần `h2-2.4.240.jar`) |
| `Address already in use` | Server đang chạy ở cửa sổ khác, hoặc cổng bị chương trình khác chiếm |
| `Database may be already in use` | Server test (mục 1.1) đang chạy sẵn rồi: mở thêm client bằng **5. Thêm 1 client test**, hoặc tắt server test cũ trước |

---

## 3. Chạy trên nhiều máy

Client tự chọn đường đi theo địa chỉ gõ ở màn hình đăng nhập:

| | Khác mạng (qua Internet) | Cùng mạng LAN hoặc Wi-Fi |
|---|---|---|
| Ô **Địa chỉ máy chủ** | tên miền của máy server, ví dụ `qsmail.abc.ts.net` | IP của máy server, hoặc bấm **Tìm máy chủ** |
| Đường đi | mọi dịch vụ dùng chung cổng 443, luôn mã hóa TLS | nối thẳng tới cổng 2525, 1100, 5000, 5001 |
| Máy server cần | Tailscale (miễn phí) | cho Java qua tường lửa |
| Máy client cần | có Internet | chung mạng với máy server |

### 3.1 Khác mạng: mỗi máy một mạng, kể cả máy ảo Linux

**Chuẩn bị, làm 1 lần trên máy server**

1. Cài [Tailscale](https://tailscale.com/download), đăng nhập bằng tài khoản Google **cá nhân**. Tài khoản của trường có thể phải chờ quản trị viên duyệt.
2. Bấm đúp `mailserver/mo-internet.bat`. Lần đầu nó in ra một địa chỉ web: mở địa chỉ đó, bấm **Enable**, rồi chạy lại file. Tên miền của máy được ghi vào `mailserver/cauhinh.properties`.
3. Chỉ khi có máy client không dùng VS Code (ví dụ máy ảo Linux): bấm đúp `dong-goi-client.bat` để tạo `CHO_MAY_KIA.zip` (khoảng 24 MB, đã điền sẵn tên miền). Sửa code client thì chạy lại file này.

**Mỗi lần dùng**

1. Máy server chạy **1. MailServer** trong VS Code. Server in ra dòng `Client o mang khac nhap dia chi: ...`.
2. Kiểm tra: dùng điện thoại đang bật 4G mở `https://<tên miền>`, thấy dòng "QSMAIL server đang chạy" là được.
3. Máy client có VS Code: mở thư mục `mail-project` (cùng phiên bản với máy server), chạy **2. MailClient**, gõ tên miền vào ô **Địa chỉ máy chủ**. Đăng nhập được một lần thì các lần sau client tự điền.
4. Máy client không có VS Code: chép `CHO_MAY_KIA.zip` sang và giải nén hết ra:
   - **Windows:** bấm đúp `MO_CLIENT.bat`, không cần cài Java. Muốn nhiều cửa sổ thì bấm nhiều lần.
   - **Linux** (ví dụ máy ảo Ubuntu): mở Terminal trong thư mục `Linux`, gõ `bash mo-client.sh 5` để mở 5 cửa sổ. Máy chưa có Java thì script tự cài và hỏi mật khẩu của máy Linux, nên chạy thử một lần trước hôm thi. Từ lần sau chỉ cần bấm phím Windows, gõ `qsmail` rồi Enter để mở một cửa sổ, không phải chạy file nào.

Máy client không cần Tailscale, SQL Server hay file `mailserver/cauhinh.properties` (file này chứa mật khẩu SQL, đừng gửi cho ai).

**Vì sao làm được:** máy server thường nằm sau NAT nên máy ở mạng khác không gọi thẳng vào được. Tailscale Funnel giữ sẵn một đường từ máy server ra ngoài, cấp cho nó một tên miền công khai, rồi chuyển mọi kết nối tới tên miền đó về cổng 5002 của máy server.

**Nên biết**

- Server đang chạy thì ai biết tên miền cũng tới được màn hình đăng nhập. Không dùng nữa thì tắt server; muốn đóng hẳn đường vào từ Internet thì chạy `mailserver\mo-internet.bat tat`.
- Phòng không có Internet thì dùng mục 3.2, hoặc bật 4G trên điện thoại rồi phát Wi-Fi.
- Đo ngày 23/12/2026: đăng nhập lần đầu với 40 thư mất 2,5 giây, tiếng gọi trễ khoảng 0,1 giây, 40 client vào cùng lúc vẫn nhận đủ tin. Gửi tệp 9 MB mất 25 đến 50 giây, tải về 7 đến 10 giây.
- Đã thử trên máy ảo Ubuntu 22.04, Java 17: 8 client cùng lúc, mỗi client dùng khoảng 110 MB RAM. Phông emoji màu của Ubuntu thì Java không vẽ được, nên hình nào không vẽ được sẽ hiện tên, ví dụ 🔥 thành `:fire:`.
- Mỗi cửa vào của Funnel giữ được 20 kết nối cùng lúc (số tự đo, Tailscale không công bố). Client chọn ngẫu nhiên trong 8 cửa và tự đổi khi gặp cửa đầy. Mỗi cửa sổ client giữ 1 kết nối, đang gọi thì 2.
- `mo-internet.bat` cho Tailscale chạy nền (unattended): tắt ứng dụng Tailscale ở khay đồng hồ thì client vẫn vào được. Nếu không có chế độ này, tắt ứng dụng là mọi client ở mạng khác mất kết nối.
- Tailscale bắt đăng nhập lại sau 180 ngày. Vừa bật xong thì chờ khoảng 1 phút địa chỉ mới vào được.
- Dự phòng khi Tailscale trục trặc: cài [Radmin VPN](https://www.radmin-vpn.com/) trên các máy Windows, cho vào chung một mạng, rồi gõ IP `26.x.x.x` của máy server như trong mạng LAN.

### 3.2 Cùng mạng LAN hoặc Wi-Fi

Lần đầu chạy server, Windows hỏi có cho Java dùng mạng không: chọn **Allow**. Nếu lỡ bấm Cancel thì mở cổng bằng tay (PowerShell, *Run as administrator*, trên máy server):

```powershell
New-NetFirewallRule -DisplayName "QSMAIL TCP" -Direction Inbound -Protocol TCP -LocalPort 2525,1100,5000 -Action Allow
```
```powershell
New-NetFirewallRule -DisplayName "QSMAIL UDP" -Direction Inbound -Protocol UDP -LocalPort 5001 -Action Allow
```

Nút **Tìm máy chủ** dùng UDP broadcast nên chỉ thấy server trong cùng mạng LAN; trong máy ảo (mạng kiểu NAT) thì phải gõ IP. Một số Wi-Fi công cộng chặn broadcast hoặc chặn các máy nhìn thấy nhau; khi đó hãy gõ IP, dùng tên miền như mục 3.1, hoặc cho các máy vào chung một điểm phát của điện thoại.

---

## 4. Kiến trúc

```
MailServer.main
 ├─ TcpServer "SMTP"  ─┐  mỗi dịch vụ: 1 thread accept + pool tối đa 200 thread, mỗi client 1 thread.
 ├─ TcpServer "POP3"  ─┤  Quá 200 client thì trả lời "ban" rồi đóng, không để client khác bị nghẽn.
 ├─ TcpServer "CHAT"  ─┘  Mỗi client = 1 Session: đọc 1 dòng → xuLy(lệnh) → trả lời
 ├─ CongInternet          Cổng 5002, chỉ nghe trong máy. Client ở mạng khác vào đây qua đường hầm Tailscale:
 │                        đọc dòng đầu (SMTP | POP3 | CHAT | VOICE) rồi giao cho đúng loại Session ở trên
 ├─ UdpServer             1 thread, không kết nối
 └─ DelayedSender         1 thread, 5 giây quét thư hẹn giờ 1 lần

Client:  *Panel (vẽ màn hình) → *Controller (xử lý) → phần mạng (Conn, SmtpClient, Pop3Client, ChatClient, VoiceClient, Camera) → server
         Conn: gõ IP thì nối thẳng, gõ tên miền thì đi qua Internet (lớp Internet).
         Mọi việc gọi mạng chạy ở luồng nền (SwingWorker) nên giao diện không bị treo.
```

Khi có thư mới, SMTP báo cho `ChatHub`, `ChatHub` đẩy lệnh `NEWMAIL` xuống người nhận đang online, client của họ tự tải lại hộp thư.

Mở code để giải thích: mỗi chức năng 1 thư mục trong `giaothuc/`, tên thư mục cho biết luôn giao thức (`guithu_smtp`, `nhanthu_pop3`, `nhantin_tcp`, `goi_udp`, `timmaychu_udp`...), server và client đặt tên giống nhau. SQL ở `mailserver/.../csdl/`, phần vẽ dùng chung ở `mailclient/.../ui/`. Bảng tra từng chức năng: [TRA_CUU_DI_THI.md](TRA_CUU_DI_THI.md).

---

## 5. Giao thức

### SMTP — cổng 2525

`EHLO` → (`STARTTLS`) → `AUTH PLAIN` → `MAIL FROM` → `RCPT TO` (nhiều lần) → `DATA` → nội dung → `.` → `QUIT`

- Bắt buộc `AUTH`, và `MAIL FROM` phải trùng tài khoản đã đăng nhập (chống giả mạo, mã 553).
- Người nhận không tồn tại hoặc ngoài domain `mailclient.local`: mã 550. Phần chữ quá 1 MB hoặc tệp quá 10 MB: mã 552.
- Hẹn giờ: `MAIL FROM:<son> HOLDUNTIL=2026-12-31T01:00:00Z` (RFC 4865, giờ UTC). Lưu nháp: `SAVE [id]`.

### POP3 — cổng 1100

| Trạng thái | Lệnh |
|---|---|
| AUTHORIZATION | `USER`, `PASS`, `STLS`, `REG ten matkhau`, `FORGOT ten`, `CHPASS ten cu moi` |
| TRANSACTION | `STAT`, `LIST`, `UIDL`, `RETR`, `TOP`, `DELE`, `RSET`, `NOOP` |
| — lệnh mở rộng | `XSTATE`, `XSTAR uid 0\|1`, `XSNOOZE uid ms`, `XMOVE uid INBOX\|TRASH\|DRAFTS`, `XRESTORE uid`, `XEMPTYTRASH`, `ATTACH id` |
| UPDATE | `QUIT`: lúc này thư đã `DELE` mới bị xóa thật |

Client gửi liền 50 lệnh `RETR` rồi mới đọc trả lời (pipelining), nhờ vậy server ở xa vẫn tải nhanh.

### Chat — cổng 5000

| Client gửi | Server trả / đẩy xuống |
|---|---|
| `LOGIN ten matkhau` | `OK LOGIN`, `USERS an:1,binh:0`, rồi các tin chưa nhận |
| `MSG den noidung` / `ALL noidung` | `MSG tu den luc noidung` (`den` = `*` nếu gửi cho mọi người) |
| `HISTORY ten` / `HISTORY *` | `HIST ...` nhiều dòng, rồi `HISTEND ten` |
| `GCREATE a,b ten` / `GADD id a,b` / `GLEAVE id` | `GINFO id thanhvien ten`, `GOPEN id`, `GGONE id` |
| `GMSG id noidung` / `GHISTORY id` | `GMSG id tu luc loai noidung` / `GHIST ...`, `GHISTEND id` |
| `CALL id THOAI\|VIDEO` / `ACCEPT id` / `HANGUP id` | `CALL id tu kieu`, `CALLOK id ma`, `CALLWHO id a,b` (ai đang trong cuộc gọi), `CALLEND id` |
| `PING` / `QUIT` / `STARTTLS` | `PONG` |
| *(server tự đẩy)* | `ONLINE ten`, `OFFLINE ten`, `NEWMAIL tu tieude`, `MAILSENT tieude`, `KICK lydo` |

### UDP — cổng 5001

- Tìm máy chủ: client phát broadcast `QSMAIL?`, server trả lời `QSMAIL! <tên máy>`.
- Gọi nhóm, client gửi: 8 byte mã cuộc gọi + 1 byte loại + dữ liệu. Server đối chiếu mã, thay mã bằng tên người gửi rồi chuyển cho những người khác trong cuộc gọi.
  - Loại 1, tiếng: mỗi 20 ms 1 gói 320 byte (8 kHz, 16 bit).
  - Loại 2, hình: 10 ảnh JPEG 320 × 240 mỗi giây, mỗi ảnh chia thành các mảnh 1200 byte = số ảnh + thứ tự mảnh + tổng số mảnh + dữ liệu.

### Cổng cho client ở mạng khác — cổng 5002

Client nối TLS tới cổng 443 của tên miền, đường hầm chuyển về cổng 5002 của máy server:

- Dòng đầu là tên dịch vụ: `SMTP`, `POP3`, `CHAT` hoặc `VOICE <mã cuộc gọi>`. Từ dòng sau nói chuyện y như khi nối thẳng.
- Trước dòng đó đường hầm chèn thêm `PROXY TCP4 <IP client> ...` để server biết IP thật (PROXY protocol v1).
- `VOICE`: các gói tiếng và hình như trên (không kèm mã), trước mỗi gói có 2 byte độ dài, nối tiếp nhau trên TCP, vì đường hầm không cho UDP đi qua. Mạng chậm thì bỏ bớt gói cũ để tiếng không trễ dần.
- `GET`: trình duyệt mở tên miền thì nhận 1 dòng chữ báo server đang chạy.

### Thử bằng tay

Windows không bật sẵn `telnet`; bật một lần bằng PowerShell quyền quản trị: `dism /online /Enable-Feature /FeatureName:TelnetClient`.
Chuỗi sau `AUTH PLAIN` là base64 của `\0ten\0matkhau`:

```powershell
[Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes("`0son`0matkhau"))
```

```
telnet 127.0.0.1 2525          telnet 127.0.0.1 1100
EHLO may                       USER ban
AUTH PLAIN <chuỗi base64>      PASS <mật khẩu>
MAIL FROM:<son>                STAT
RCPT TO:<ban>                  LIST
DATA                           RETR 1
Subject: Thu tu telnet         DELE 1
                               QUIT
Xin chao
.
QUIT
```

Wireshark: bắt ở *Adapter for loopback traffic capture* (cùng máy) hoặc card Wi-Fi, lọc `tcp.port == 2525`. Không bật TLS thì đọc được cả nội dung lẫn mật khẩu; tick **Mã hóa kết nối (TLS)** ở màn hình đăng nhập thì chỉ thấy dữ liệu đã mã hóa.

---

## 6. Cơ sở dữ liệu

```
users ──< mailboxes (INBOX, SENT, DRAFTS, TRASH, SCHEDULED) ──< mails ──< attachments
users ──< chat_messages (receiver_id NULL = gửi mọi người, delivered = 0: người nhận đang offline)
chat_groups ──< group_members (last_msg_id = tin cuối đã nhận) >── users
chat_groups ──< group_messages
```

Server test (mục 1.1) có đúng các bảng này nhưng nằm trong CSDL H2 riêng.

Kết nối tới SQL Server dùng xong được cất lại cho câu SQL sau (connection pool tự viết, giữ tối đa 20 cái), vì mỗi lần đăng nhập SQL Server tốn thời gian hơn nhiều so với chạy câu SQL.

Mật khẩu không lưu thô: lưu PBKDF2-HMAC-SHA256 kèm salt riêng cho từng tài khoản. Xem dữ liệu bằng SSMS hoặc `sqlcmd`:

```sql
SELECT id, username, created_at FROM users;

SELECT u.username AS chu_hop_thu, b.name AS thu_muc, m.sender, m.subject, m.sent_at
FROM mails m JOIN mailboxes b ON b.id = m.mailbox_id JOIN users u ON u.id = b.user_id
ORDER BY m.id DESC;

SELECT s.username AS tu, ISNULL(r.username, '*') AS den, c.content, c.delivered
FROM chat_messages c JOIN users s ON s.id = c.sender_id LEFT JOIN users r ON r.id = c.receiver_id;
```

---

## 7. Giới hạn đã biết

- **Quên mật khẩu** đặt lại thành `Admin123` mà không xác minh, nên ai biết tên đăng nhập cũng làm được. Vì vậy server chỉ nhận lệnh này từ client cùng mạng, từ Internet thì từ chối.
- Trong mạng LAN, TLS tắt sẵn để còn minh họa bằng Wireshark; chứng chỉ là tự ký: lần đầu client ghi nhớ dấu vân tay, lần sau khác thì từ chối (giống SSH); tiếng và hình cuộc gọi (UDP) chưa mã hóa. Qua Internet thì mọi thứ đều mã hóa, kể cả cuộc gọi.
- Đường qua Internet dựa vào dịch vụ miễn phí của Tailscale, tốc độ thay đổi theo lúc.
- Chỉ gửi trong domain `mailclient.local`, chưa tra DNS MX để gửi ra Internet.
- Mỗi tài khoản chỉ có 1 phiên POP3 và 1 phiên chat cùng lúc (đăng nhập nơi khác thì phiên chat cũ bị ngắt).
