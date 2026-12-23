@echo off
rem Mo QSMAIL tren Windows, khong can cai Java. Muon nhieu cua so thi bam dup nhieu lan.
cd /d "%~dp0"
if not exist QSMAIL-Client\QSMAIL-Client.exe goto giainen

rem Java khong chay duoc trong thu muc co dau tieng Viet, nen chep client sang thu muc Public (lan dau hoi lau).
set DICH=%PUBLIC%\QSMAIL-Client
robocopy QSMAIL-Client "%DICH%" /E /R:1 /W:1 /NJH /NJS /NDL /NFL /NP > nul
if errorlevel 8 goto loi

rem Dia chi server dien san. Doi server khac thi sua file may-chu.txt.
set /p MAYCHU=<may-chu.txt
set JAVA_TOOL_OPTIONS=-Dmaychu=%MAYCHU%
start "" "%DICH%\QSMAIL-Client.exe"
exit /b

:loi
echo Khong chep duoc client sang %DICH%. Hay dong cac cua so QSMAIL dang mo roi thu lai.
pause
exit /b 1

:giainen
echo Hay giai nen het file zip ra 1 thu muc roi moi bam MO_CLIENT.bat.
pause
exit /b 1
