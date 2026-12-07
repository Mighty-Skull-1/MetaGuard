@echo off
title MetaGuard test server (Paper 1.21.11)
cd /d "%~dp0test-server"
if not exist paper-1.21.11.jar (
  echo Run run-test.bat first. It downloads the server.
  pause
  exit /b
)
for /f "delims=" %%f in ('dir /b /o-d "%~dp0build\libs\MetaGuard-*.jar" 2^>nul') do (copy /y "%~dp0build\libs\%%f" "plugins\MetaGuard.jar" >nul & goto copied)
:copied
java -Xms1G -Xmx2G -jar paper-1.21.11.jar --nogui
pause
