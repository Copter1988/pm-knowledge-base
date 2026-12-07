param(
    [int]$MySqlPort = 3307
)

$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "portable-common.ps1")

$startedForBackup = $false
try {
    Ensure-PortableDirectories
    Write-PortableMySqlConfig -Port $MySqlPort
    $dbConfig = Read-PortableDbConfig
    if (-not $dbConfig -or -not (Test-PortableMySqlInitialized)) {
        throw "数据库尚未初始化，请先运行启动系统.bat。"
    }

    if (-not (Test-PortListening -Port $MySqlPort)) {
        [void](Start-PortableMySql -Port $MySqlPort -RootPassword $dbConfig["ROOT_PASSWORD"])
        $startedForBackup = $true
    }

    $clientConfig = New-MySqlClientConfig -User $dbConfig["APP_USER"] -Password $dbConfig["APP_PASSWORD"] -Port $MySqlPort
    $stamp = Get-Date -Format "yyyyMMdd_HHmmss"
    $output = Join-Path $script:BackupDir "tpjy_backup_$stamp.sql"
    try {
        & (Join-Path $script:MySqlBin "mysqldump.exe") "--defaults-extra-file=$clientConfig" `
            --single-transaction --no-tablespaces --routines --events --default-character-set=utf8mb4 `
            --result-file=$output tpjy
        if ($LASTEXITCODE -ne 0) {
            throw "mysqldump 执行失败。"
        }
    }
    finally {
        Remove-Item -LiteralPath $clientConfig -Force -ErrorAction SilentlyContinue
    }

    $hash = Get-FileHash -LiteralPath $output -Algorithm SHA256
    Write-Utf8NoBom -Path "$output.sha256.txt" -Content "$($hash.Hash)  $([IO.Path]::GetFileName($output))`r`n"
    Write-Host "数据库备份完成：$output" -ForegroundColor Green
    Write-Host "校验文件：$output.sha256.txt"
}
catch {
    Write-Host "备份失败：$($_.Exception.Message)" -ForegroundColor Red
    exit 1
}
finally {
    if ($startedForBackup) {
        try {
            Stop-PortableMySql -Port $MySqlPort -Config $dbConfig
        }
        catch {
            Write-Host "备份完成后停止临时 MySQL 失败：$($_.Exception.Message)" -ForegroundColor Yellow
        }
    }
}
