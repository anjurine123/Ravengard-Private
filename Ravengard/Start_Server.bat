@echo off
setlocal
cd /d "%~dp0" || exit /b 1
title Ravengard

rem Keep level-name intact so the plugin still sees maps/tutorial.
set "level="
for /f "tokens=1,* delims==" %%A in (server.properties) do if "%%A"=="level-name" set "level=%%B"
if not defined level goto missing
set "level=%level:/=\%"
if not exist "%level%\level.dat" goto missing

rem A new world container also isolates players, even after an unclean stop.
set "instance=matches\round-%RANDOM%-%RANDOM%"
mkdir "%instance%" || exit /b 1
robocopy "%level%" "%instance%\%level%" /E /XJ /R:1 /W:1 /NFL /NDL /NJH /NJS /NP ^
    /XD "%CD%\%level%\players" "%CD%\%level%\playerdata" "%CD%\%level%\stats" "%CD%\%level%\advancements" ^
    /XF session.lock level.dat_old
if errorlevel 8 (
    echo Failed to copy the match template. Paper was not started.
    rd /s /q "%instance%"
    exit /b 1
)

"C:\Users\MSI\.jdks\temurin-25\bin\java.exe" -Djava.net.useSystemProxies=true -Dfile.encoding=UTF-8 -Xms1g -Xmx2g -jar paper-26.3.jar --world-dir "%instance%" %*
set "result=%errorlevel%"
rd /s /q "%instance%"
if "%~1"=="" pause
exit /b %result%

:missing
echo Missing match template: check level-name in server.properties.
exit /b 1
