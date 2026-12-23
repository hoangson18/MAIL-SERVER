@echo off
rem Bien dich roi mo client. Chay nhieu lan de mo nhieu cua so. Doi cong:  chay-client.bat -Dsmtp.port=25
title QSMAIL - Client
cd /d "%~dp0mailclient"
javac -encoding UTF-8 -sourcepath src -d build src\mailclient\MailClient.java
if errorlevel 1 goto loi
java %* -cp build mailclient.MailClient
exit /b

:loi
echo.
echo Khong bien dich duoc. Neu may bao khong co lenh javac thi can cai JDK 17 tro len.
pause
exit /b 1
