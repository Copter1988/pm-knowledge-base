param(
    [int]$Port = 8080
)

$ErrorActionPreference = "Stop"
$root = Split-Path $PSScriptRoot -Parent
$jar = Join-Path $PSScriptRoot "tpjy-1.0.0.jar"
$ffmpegDir = Join-Path $PSScriptRoot "ffmpeg"
$ffmpeg = Join-Path $ffmpegDir "ffmpeg.exe"
$ffmpegZip = Join-Path $ffmpegDir "ffmpeg.zip"

Set-Location $root

if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
    throw "未找到 Java。请安装 JDK 17，并把 java.exe 加入 PATH。"
}
if (-not (Test-Path -LiteralPath $jar)) {
    throw "未找到程序文件：$jar"
}

if (-not $env:TPJY_DB_USER) {
    $env:TPJY_DB_USER = "root"
}
if (-not $env:TPJY_DB_PASSWORD) {
    $secure = Read-Host "请输入本机 MySQL 密码" -AsSecureString
    $ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
    try {
        $env:TPJY_DB_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr)
    }
    finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr)
    }
}

if (-not (Test-Path -LiteralPath $ffmpeg) -and (Test-Path -LiteralPath $ffmpegZip)) {
    Write-Host '首次运行：正在解压包内 ffmpeg...'
    Expand-Archive -LiteralPath $ffmpegZip -DestinationPath $ffmpegDir -Force
}

if (Test-Path -LiteralPath $ffmpeg) {
    $env:FFMPEG_PATH = $ffmpeg
}

$python = Join-Path $root ".ocr-venv\Scripts\python.exe"
if (-not (Test-Path -LiteralPath $python)) {
    Write-Warning '未找到 .ocr-venv。系统仍可运行，但自动 OCR/Vosk 不可用；请先运行“安装本地识别环境.bat”。'
}

Write-Host ""
Write-Host "天平校验视频分析系统正在启动"
Write-Host "本机地址: http://localhost:$Port/login"
Write-Host "按 Ctrl+C 停止服务"
Write-Host ""

& java -jar $jar "--server.port=$Port"
