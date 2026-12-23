@echo off
rem Chay 1 lan tren may lam server:
rem   1. dung tai khoan Windows hien tai tao CSDL MailDB va tai khoan SQL "mailapp" (chi co quyen trong MailDB)
rem   2. ghi tai khoan do vao cauhinh.properties de server doc
cd /d "%~dp0"
for /f %%m in ('powershell -NoProfile -Command "'Qs1-' + [guid]::NewGuid().ToString('N')"') do set MK=%%m
sqlcmd -S localhost\SQLEXPRESS -E -C -b -v MK="%MK%" -i cai-dat-csdl.sql
if errorlevel 1 goto loi

> cauhinh.properties echo # Tai khoan SQL Server rieng cua may nay (do cai-dat-csdl.bat tao)
>> cauhinh.properties echo db.user=mailapp
>> cauhinh.properties echo db.pass=%MK%
echo Xong. Bay gio chay chay-server.bat
pause
exit /b

:loi
echo.
echo Khong tao duoc. Kiem tra: dich vu SQL Server (SQLEXPRESS) dang chay chua,
echo tai khoan Windows nay co phai la nguoi da cai SQL Server khong, may co lenh sqlcmd khong.
pause
exit /b 1
