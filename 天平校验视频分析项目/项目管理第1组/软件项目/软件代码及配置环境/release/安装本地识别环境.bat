@echo off
chcp 65001 >nul
cd /d "%~dp0"
set "ROOT=%~dp0.."
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%ROOT%\scripts\setup-local-ocr.ps1"
if errorlevel 1 goto :failed
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%ROOT%\scripts\setup-local-speech.ps1"
if errorlevel 1 goto :failed
echo.
echo 本地 OCR 与 Vosk 环境安装完成。
pause
exit /b 0

:failed
echo.
echo 安装失败，请检查 Python 3、网络或错误提示。
pause
exit /b 1
