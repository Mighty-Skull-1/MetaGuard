@echo off
title MetaGuard test server (Paper 1.21.11)
cd /d "%~dp0test-server"
if not exist paper-1.21.11.jar (
  echo Run run-test.bat first. It downloads the server.
  pause
  exit /b
)
if exist "%~dp0build\libs\MetaGuard-1.0.0.jar" copy /y "%~dp0build\libs\MetaGuard-1.0.0.jar" "plugins\MetaGuard.jar" >nul
java -Xms1G -Xmx2G -jar paper-1.21.11.jar --nogui
pause
