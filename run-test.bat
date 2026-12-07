@echo off
title MetaGuard - build and test
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0tools\run-test.ps1"
echo.
echo Done. You can close this window.
timeout /t 15
