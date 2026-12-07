param(
    [int]$Port = 8080,
    [int]$MySqlPort = 3307,
    [switch]$NoBrowser
)

$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "portable-common.ps1")

try {
    Ensure-PortableDirectories
    Write-PortableMySqlConfig -Port $MySqlPort

    $dbConfig = Read-PortableDbConfig
    if (-not (Test-PortableMySqlInitialized)) {
        if ($dbConfig) {
            throw "数据库系统表不存在，但配置仍保留。为避免误操作，已停止自动初始化。"
        }

        Initialize-PortableMySqlData
        [void](Start-PortableMySql -Port $MySqlPort -RootPassword "")

        $rootPassword = New-PortablePassword
        $appPassword = New-PortablePassword
        $sql = @"
ALTER USER 'root'@'localhost' IDENTIFIED BY '$rootPassword';
CREATE DATABASE IF NOT EXISTS tpjy CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'tpjy_app'@'localhost' IDENTIFIED BY '$appPassword';
CREATE USER IF NOT EXISTS 'tpjy_app'@'127.0.0.1' IDENTIFIED BY '$appPassword';
GRANT ALL PRIVILEGES ON tpjy.* TO 'tpjy_app'@'localhost';
GRANT ALL PRIVILEGES ON tpjy.* TO 'tpjy_app'@'127.0.0.1';
FLUSH PRIVILEGES;
"@
        Invoke-PortableMySqlQuery -Query $sql -User "root" -Password "" -Port $MySqlPort
        Write-PortableDbConfig -AppUser "tpjy_app" -AppPassword $appPassword -RootPassword $rootPassword
        $dbConfig = Read-PortableDbConfig
    }
    else {
        if (-not $dbConfig) {
            throw "数据库已经初始化，但 data\config\db.env 缺失。为避免数据无法登录，请从备份恢复该文件。"
        }
        [void](Start-PortableMySql -Port $MySqlPort -RootPassword $dbConfig["ROOT_PASSWORD"])
    }

    if (-not (Test-PortableMySqlCredentials -User $dbConfig["APP_USER"] -Password $dbConfig["APP_PASSWORD"] -Port $MySqlPort)) {
        throw "便携 MySQL 已启动，但应用数据库账号验证失败。"
    }

    Write-Host ""
    Write-Host "正在启动天平校验视频分析系统..." -ForegroundColor Cyan
    [void](Start-PortableApplication -Port $Port -MySqlPort $MySqlPort -DbConfig $dbConfig)

    $url = "http://localhost:$Port/login"
    Write-Host ""
    Write-Host "系统已启动：$url" -ForegroundColor Green
    Write-Host "本机 MySQL 使用 127.0.0.1:$MySqlPort，仅本机可访问。"
    Write-Host "其他电脑使用本机局域网 IP 加端口 $Port 访问。"
    Write-Host "停止系统请双击“停止系统.bat”。"
    if (-not $NoBrowser) {
        Start-Process $url
    }
}
catch {
    Write-Host ""
    Write-Host "启动失败：$($_.Exception.Message)" -ForegroundColor Red
    Write-Host "日志目录：$script:LogDir"
    exit 1
}
