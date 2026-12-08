param(
    [int]$MySqlPort = 3307
)

$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "portable-common.ps1")

try {
    $dbConfig = Read-PortableDbConfig
    Ensure-PortableDirectories
    Set-Content -LiteralPath $script:StopRequestedFile -Value (Get-Date -Format 'o') -Encoding ASCII
    Stop-PortableSupervisor
    Stop-PortableApplication
    Stop-PortableMySql -Port $MySqlPort -Config $dbConfig
    Write-Host "系统已停止。数据库和上传文件仍保存在 data 目录。" -ForegroundColor Green
}
catch {
    Write-Host "停止失败：$($_.Exception.Message)" -ForegroundColor Red
    exit 1
}
finally {
    Remove-Item -LiteralPath $script:StopRequestedFile -Force -ErrorAction SilentlyContinue
}
