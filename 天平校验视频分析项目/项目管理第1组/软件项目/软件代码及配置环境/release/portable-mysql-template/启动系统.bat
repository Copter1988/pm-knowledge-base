@echo off
chcp 65001 >nul
cd /d "%~dp0"
start "" /min powershell.exe -NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden -File "%~dp0scripts\start-portable.ps1" -Supervise
exit /b 0
