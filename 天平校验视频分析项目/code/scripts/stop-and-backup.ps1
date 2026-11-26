param(
    [string]$DbUser = $env:TPJY_DB_USER,
    [string]$DbPassword = $env:TPJY_DB_PASSWORD,
    [int]$Port = 8080,
    [string]$BackupDir = (Join-Path $env:USERPROFILE "TPJY\backups")
)

$ErrorActionPreference = "Stop"

Write-Host "Backing up the database before stopping the service..." -ForegroundColor Cyan
if ([string]::IsNullOrWhiteSpace($DbUser) -or [string]::IsNullOrWhiteSpace($DbPassword)) {
    throw "Provide TPJY_DB_USER and TPJY_DB_PASSWORD as parameters or environment variables."
}

$backupScript = Join-Path $PSScriptRoot "backup-tpjy.ps1"
$oldUser = $env:TPJY_DB_USER
$oldPassword = $env:TPJY_DB_PASSWORD
try {
    $env:TPJY_DB_USER = $DbUser
    $env:TPJY_DB_PASSWORD = $DbPassword
    & $backupScript -OutDir $BackupDir
    if ($LASTEXITCODE -ne 0) {
        throw "Database backup failed; the service was not stopped."
    }
} finally {
    if ($null -eq $oldUser) {
        Remove-Item Env:TPJY_DB_USER -ErrorAction SilentlyContinue
    } else {
        $env:TPJY_DB_USER = $oldUser
    }
    if ($null -eq $oldPassword) {
        Remove-Item Env:TPJY_DB_PASSWORD -ErrorAction SilentlyContinue
    } else {
        $env:TPJY_DB_PASSWORD = $oldPassword
    }
}

$listener = Get-NetTCPConnection -State Listen -LocalPort $Port -ErrorAction SilentlyContinue |
    Select-Object -First 1
if ($listener) {
    Stop-Process -Id $listener.OwningProcess
    Write-Host "Service stopped, PID: $($listener.OwningProcess)" -ForegroundColor Green
} else {
    Write-Host "No service is listening on port $Port."
}
