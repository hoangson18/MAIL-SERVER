@echo off
rem Bien dich roi chay server. Doi cong khong can sua code, vd:  chay-server.bat -Dsmtp.port=25
title QSMAIL - Server
cd /d "%~dp0mailserver"
javac -encoding UTF-8 -sourcepath src -d build src\mailserver\MailServer.java
if errorlevel 1 goto loi
java %* -cp build mailserver.MailServer
pause
exit /b

:loi
echo.
echo Khong bien dich duoc. Neu may bao khong co lenh javac thi can cai JDK 17 tro len.
pause
exit /b 1
