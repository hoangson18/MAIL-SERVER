@echo off
rem Chay 1 lan tren may lam server, de client o mang khac vao duoc. Truoc do: cai Tailscale (tailscale.com/download) va dang nhap.
rem   1. bat Tailscale Funnel: dua cong 5002 (CongInternet) cua may nay ra Internet, co ma hoa TLS
rem   2. cho Tailscale chay nen: lo tat ung dung o khay dong ho thi duong vao van con
rem   3. ghi ten mien cua may nay vao cauhinh.properties, de server in ra khi chay va dong-goi-client.bat dien san cho client
rem Khong cho vao tu Internet nua:  mo-internet.bat tat
cd /d "%~dp0"
set TS="%ProgramFiles%\Tailscale\tailscale.exe"
if not exist %TS% goto chuacai
if "%1"=="tat" goto tat

%TS% set --hostname=qsmail --unattended=true
%TS% up
%TS% funnel --bg --tls-terminated-tcp=443 --proxy-protocol=1 tcp://127.0.0.1:5002
if errorlevel 1 goto loi
set TENMIEN=
for /f %%m in ('powershell -NoProfile -Command "(& $env:TS.Trim([char]34) status --json | ConvertFrom-Json).Self.DNSName.TrimEnd([char]46)"') do set TENMIEN=%%m
if "%TENMIEN%"=="" goto loi

rem Ghi dong ten mien len dau file, roi chep lai cac dong khac (tai khoan SQL Server) giu nguyen.
> cauhinh.tam echo internet.tenmien=%TENMIEN%
if exist cauhinh.properties findstr /v /b "internet.tenmien=" cauhinh.properties >> cauhinh.tam
move /y cauhinh.tam cauhinh.properties > nul
echo.
echo Xong. Chay server, roi client o mang khac nhap dia chi:  %TENMIEN%
echo Thu nhanh: chay server, cho khoang 1 phut, roi mo https://%TENMIEN% bang dien thoai dang dung 4G.
pause
exit /b

:tat
%TS% funnel reset
%TS% set --unattended=false
echo Da tat. Client chi con vao duoc bang IP trong mang LAN.
pause
exit /b

:chuacai
echo May nay chua cai Tailscale. Tai o https://tailscale.com/download, cai va dang nhap roi chay lai file nay.
pause
exit /b 1

:loi
echo.
echo Khong bat duoc. Kiem tra: Tailscale da dang nhap chua, may co Internet khong.
echo Lan dau Tailscale in ra 1 dia chi web: mo dia chi do, bam Enable roi chay lai file nay.
pause
exit /b 1
