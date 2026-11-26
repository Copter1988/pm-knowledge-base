param(
    [string]$DbUser = $env:TPJY_DB_USER,
    [string]$DbPassword = $env:TPJY_DB_PASSWORD,
    [int]$Port = 8080,
    [string]$FfmpegPath = $env:FFMPEG_PATH
)

$ErrorActionPreference = "Stop"
$projectRoot = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot ".."))
$jar = Join-Path $projectRoot "target\tpjy-1.0.0.jar"

if ([string]::IsNullOrWhiteSpace($DbUser) -or [string]::IsNullOrWhiteSpace($DbPassword)) {
    throw "Provide TPJY_DB_USER and TPJY_DB_PASSWORD as parameters or environment variables."
}
if (-not (Test-Path -LiteralPath $jar)) {
    throw "JAR not found. Run: mvn -s mvn-settings.xml -DskipTests package"
}
if ([string]::IsNullOrWhiteSpace($FfmpegPath)) {
    $FfmpegPath = "E:\ffmpeg\bin\ffmpeg.exe"
}
if (-not (Test-Path -LiteralPath $FfmpegPath)) {
    throw "ffmpeg not found: $FfmpegPath"
}
$speechPython = Join-Path $projectRoot ".ocr-venv\Scripts\python.exe"
$speechWorker = Join-Path $projectRoot "scripts\local_speech_worker.py"
$speechModel = Join-Path $projectRoot "models\vosk-model-small-cn-0.22"
if (-not (Test-Path -LiteralPath $speechPython) -or
    -not (Test-Path -LiteralPath $speechWorker) -or
    -not (Test-Path -LiteralPath $speechModel)) {
    throw "Local speech files are incomplete. Run scripts\setup-local-speech.ps1 once."
}

$listener = Get-NetTCPConnection -State Listen -LocalPort $Port -ErrorAction SilentlyContinue |
    Select-Object -First 1
if ($listener) {
    throw "Port $Port is already in use by PID $($listener.OwningProcess)."
}

$defaultRoute = Get-NetRoute -DestinationPrefix "0.0.0.0/0" -ErrorAction SilentlyContinue |
    Sort-Object RouteMetric, InterfaceMetric |
    Select-Object -First 1
$lanIp = $null
if ($defaultRoute) {
    $lanIp = Get-NetIPAddress -AddressFamily IPv4 -InterfaceIndex $defaultRoute.InterfaceIndex `
        -ErrorAction SilentlyContinue |
        Where-Object { $_.IPAddress -notlike "127.*" -and $_.IPAddress -notlike "169.254.*" } |
        Select-Object -First 1 -ExpandProperty IPAddress
}

Write-Host ""
Write-Host "TPJY Balance System - LAN startup" -ForegroundColor Cyan
Write-Host "Local: http://127.0.0.1:$Port/login"
if ($lanIp) {
    Write-Host "LAN:   http://${lanIp}:$Port/login" -ForegroundColor Green
} else {
    Write-Host "LAN IPv4 was not detected automatically. Run ipconfig to check it." -ForegroundColor Yellow
}
Write-Host "The first run requires an inbound Windows Firewall rule for TCP $Port."
Write-Host "Before stopping the service, run scripts\stop-and-backup.ps1."
Write-Host ""

$env:TPJY_DB_USER = $DbUser
$env:TPJY_DB_PASSWORD = $DbPassword
$env:FFMPEG_PATH = $FfmpegPath

Push-Location $projectRoot
try {
    & java -jar $jar "--server.port=$Port" "--server.address=0.0.0.0" `
        "--app.ffmpeg-path=$FfmpegPath" `
        "--app.speech-python-path=$speechPython" `
        "--app.speech-worker-path=$speechWorker" `
        "--app.speech-model-path=$speechModel"
} finally {
    Pop-Location
}
