@echo off
chcp 65001 >nul
cd /d "%~dp0"
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\backup-db.ps1"
if errorlevel 1 pause
timeout /t 3 >nul
