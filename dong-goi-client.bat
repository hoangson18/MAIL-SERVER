@echo off
rem Dong goi client de dem sang may khac: tao CHO_MAY_KIA.zip (Windows co san Java, Linux chay bang mo-client.sh).
rem Dia chi server lay trong mailserver\cauhinh.properties (do mailserver\mo-internet.bat ghi). Muon dat dia chi khac:
rem   dong-goi-client.bat 192.168.1.5
title QSMAIL - Dong goi client
cd /d "%~dp0"
set MAYCHU=%1
if "%MAYCHU%"=="" for /f "tokens=2 delims==" %%m in ('findstr /b "internet.tenmien=" mailserver\cauhinh.properties 2^>nul') do set MAYCHU=%%m
if "%MAYCHU%"=="" goto chuaco

rem Lam trong thu muc Public vi jpackage khong chay duoc voi duong dan co dau tieng Viet.
set T=%PUBLIC%\qsmail-dong-goi
if exist "%T%" rmdir /s /q "%T%"
mkdir "%T%\lop" "%T%\jar" "%T%\goi\Linux"

echo [1/3] Bien dich
javac -encoding UTF-8 --release 17 -sourcepath mailclient\src -d "%T%\lop" mailclient\src\mailclient\MailClient.java || goto loi
jar --create --file "%T%\jar\qsmail-client.jar" --main-class mailclient.MailClient -C "%T%\lop" . || goto loi

echo [2/3] Dong goi kem Java cho Windows
jpackage --type app-image --name QSMAIL-Client --input "%T%\jar" --main-jar qsmail-client.jar --add-modules java.desktop,jdk.crypto.ec --dest "%T%\goi" || goto loi
copy /y "%T%\jar\qsmail-client.jar" "%T%\goi\Linux" > nul || goto loi
copy /y dong-goi\mo-client.sh "%T%\goi\Linux" > nul || goto loi
copy /y dong-goi\qsmail.png "%T%\goi\Linux" > nul || goto loi
copy /y dong-goi\MO_CLIENT.bat "%T%\goi" > nul || goto loi
copy /y dong-goi\DOC_TRUOC.txt "%T%\goi" > nul || goto loi
> "%T%\goi\may-chu.txt" echo %MAYCHU%

echo [3/3] Nen
if exist CHO_MAY_KIA.zip del CHO_MAY_KIA.zip
"%SystemRoot%\System32\tar.exe" -a -c -f CHO_MAY_KIA.zip -C "%T%\goi" DOC_TRUOC.txt MO_CLIENT.bat may-chu.txt QSMAIL-Client Linux || goto loi
rmdir /s /q "%T%"
echo.
echo Xong: CHO_MAY_KIA.zip, dia chi server dien san la %MAYCHU%
pause
exit /b

:chuaco
echo Chua biet dia chi server. Chay mailserver\mo-internet.bat truoc, hoac ghi ro:  dong-goi-client.bat 192.168.1.5
pause
exit /b 1

:loi
echo.
echo Khong dong goi duoc. Neu may bao khong co lenh javac, jar hoac jpackage thi can cai JDK 17 tro len.
pause
exit /b 1
