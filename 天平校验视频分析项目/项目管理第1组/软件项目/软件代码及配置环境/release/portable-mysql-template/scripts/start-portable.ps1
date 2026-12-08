param(
    [int]$Port = 8080,
    [int]$MySqlPort = 3307,
    [switch]$NoBrowser,
    [switch]$Supervise
)

$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "portable-common.ps1")

function Write-LauncherLog {
    param([string]$Message)
    Ensure-PortableDirectories
    $logFile = Join-Path $script:LogDir "launcher.log"
    Add-Content -LiteralPath $logFile -Value "[$(Get-Date -Format 'yyyy-MM-dd HH:mm:ss')] $Message" -Encoding UTF8
}

function Test-SupervisorRunning {
    if (-not (Test-Path -LiteralPath $script:SupervisorPidFile)) {
        return $false
    }
    try {
        $supervisorId = [int](Get-Content -LiteralPath $script:SupervisorPidFile -Raw).Trim()
        $processInfo = Get-CimInstance Win32_Process -Filter "ProcessId=$supervisorId" -ErrorAction SilentlyContinue
        return [bool]($processInfo -and
            $processInfo.CommandLine -and
            $processInfo.CommandLine.Contains("start-portable.ps1") -and
            $processInfo.CommandLine.Contains($script:PackageRoot))
    }
    catch {
        return $false
    }
}

# The hidden PowerShell launcher keeps this process alive independently from the visible batch window.
if ($Supervise -and (Test-SupervisorRunning)) {
    $deadline = (Get-Date).AddSeconds(30)
    while ((Get-Date) -lt $deadline -and -not (Test-AppReady -Port $Port)) {
        Start-Sleep -Milliseconds 500
    }
    if (-not $NoBrowser) {
        Start-Process "http://localhost:$Port/login"
    }
    exit 0
}

try {
    Ensure-PortableDirectories
    Remove-Item -LiteralPath $script:StopRequestedFile -Force -ErrorAction SilentlyContinue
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

    if ($Supervise) {
        Set-Content -LiteralPath $script:SupervisorPidFile -Value $PID -Encoding ASCII
        Write-LauncherLog "守护进程已启动，PID=$PID"

        while ($true) {
            Start-Sleep -Seconds 3
            if (Test-Path -LiteralPath $script:StopRequestedFile) {
                Write-LauncherLog "检测到停止请求，守护进程退出。"
                break
            }
            try {
                if (-not (Test-PortListening -Port $MySqlPort)) {
                    Write-LauncherLog "检测到 MySQL 已退出，正在自动重启。"
                    [void](Start-PortableMySql -Port $MySqlPort -RootPassword $dbConfig["ROOT_PASSWORD"])
                }
                if (-not (Test-AppReady -Port $Port)) {
                    if (Test-PortListening -Port $Port) {
                        continue
                    }
                    Write-LauncherLog "检测到应用已退出，正在自动重启。"
                    [void](Start-PortableApplication -Port $Port -MySqlPort $MySqlPort -DbConfig $dbConfig)
                }
            }
            catch {
                Write-LauncherLog "自动恢复失败：$($_.Exception.Message)"
            }
        }
    }
}
catch {
    Write-Host ""
    Write-Host "启动失败：$($_.Exception.Message)" -ForegroundColor Red
    Write-Host "日志目录：$script:LogDir"
    Write-LauncherLog "启动失败：$($_.Exception.Message)"
    exit 1
}
finally {
    if (Test-Path -LiteralPath $script:SupervisorPidFile) {
        try {
            $currentId = (Get-Content -LiteralPath $script:SupervisorPidFile -Raw).Trim()
            if ($currentId -eq [string]$PID) {
                Remove-Item -LiteralPath $script:SupervisorPidFile -Force -ErrorAction SilentlyContinue
            }
        }
        catch {}
    }
}
