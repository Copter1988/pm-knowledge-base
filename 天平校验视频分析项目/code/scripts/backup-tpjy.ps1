param(
    [string]$DbHost = "127.0.0.1",
    [string]$DbName = "tpjy",
    [string]$OutDir = (Join-Path $PSScriptRoot "..\backups"),
    [string]$MySqlDump = "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqldump.exe",
    [int]$KeepDays = 30
)

$ErrorActionPreference = "Stop"
$dbUser = $env:TPJY_DB_USER
$dbPassword = $env:TPJY_DB_PASSWORD
if ([string]::IsNullOrWhiteSpace($dbUser) -or [string]::IsNullOrWhiteSpace($dbPassword)) {
    throw "Set TPJY_DB_USER and TPJY_DB_PASSWORD before backing up."
}
if (-not (Test-Path -LiteralPath $MySqlDump)) {
    throw "mysqldump not found: $MySqlDump"
}

$backupRoot = [System.IO.Path]::GetFullPath($OutDir)
New-Item -ItemType Directory -Path $backupRoot -Force | Out-Null
$stamp = Get-Date -Format "yyyyMMdd-HHmmss"
$backupFile = Join-Path $backupRoot "tpjy-$stamp.sql"
$optionFile = [System.IO.Path]::GetTempFileName()

try {
    $client = "[client]`r`nuser=$dbUser`r`npassword=$dbPassword`r`nhost=$DbHost`r`n"
    $utf8NoBom = New-Object System.Text.UTF8Encoding($false)
    [System.IO.File]::WriteAllText($optionFile, $client, $utf8NoBom)

    & $MySqlDump "--defaults-extra-file=$optionFile" "--single-transaction" `
        "--routines" "--triggers" "--result-file=$backupFile" $DbName
    if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath $backupFile)) {
        throw "mysqldump failed with exit code $LASTEXITCODE."
    }

    $cutoff = (Get-Date).AddDays(-$KeepDays)
    Get-ChildItem -LiteralPath $backupRoot -Filter "tpjy-*.sql" -File |
        Where-Object { $_.LastWriteTime -lt $cutoff } |
        Remove-Item -Force

    Write-Output "Backup created: $backupFile"
} finally {
    if (Test-Path -LiteralPath $optionFile) {
        Remove-Item -LiteralPath $optionFile -Force
    }
}
