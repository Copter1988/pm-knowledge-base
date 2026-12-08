Set-StrictMode -Version Latest

function Initialize-PortablePackageRoot {
    param([Parameter(Mandatory = $true)][string]$PhysicalRoot)

    $physicalRoot = [System.IO.Path]::GetFullPath($PhysicalRoot)
    if ($physicalRoot -match '^[\x20-\x7E]+$' -and $physicalRoot -notmatch '\s') {
        return $physicalRoot
    }

    $sha = [System.Security.Cryptography.SHA256]::Create()
    try {
        $bytes = [System.Text.Encoding]::UTF8.GetBytes($physicalRoot)
        $hashBytes = $sha.ComputeHash($bytes)
    }
    finally {
        $sha.Dispose()
    }
    $hashText = ([System.BitConverter]::ToString($hashBytes)).Replace("-", "").Substring(0, 16).ToLowerInvariant()
    $aliasBase = Join-Path $env:PUBLIC "TPJY-Portable-Runtime"
    $aliasPath = Join-Path $aliasBase $hashText

    if (-not (Test-Path -LiteralPath $aliasBase)) {
        New-Item -ItemType Directory -Path $aliasBase -Force | Out-Null
    }

    $existing = Get-Item -LiteralPath $aliasPath -Force -ErrorAction SilentlyContinue
    if ($existing) {
        $existingTarget = @($existing.Target)[0]
        if ($existingTarget -and
            [System.IO.Path]::GetFullPath($existingTarget).Equals(
                $physicalRoot,
                [StringComparison]::OrdinalIgnoreCase
            )) {
            return $aliasPath
        }
        Remove-Item -LiteralPath $aliasPath -Force
    }

    Write-Host "正在建立兼容运行路径：$aliasPath"
    New-Item -ItemType Junction -Path $aliasPath -Target $physicalRoot | Out-Null
    return $aliasPath
}

$script:PhysicalPackageRoot = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot ".."))
$script:PackageRoot = Initialize-PortablePackageRoot -PhysicalRoot $script:PhysicalPackageRoot
$script:MySqlHome = Join-Path $script:PackageRoot "mysql"
$script:MySqlBin = Join-Path $script:MySqlHome "bin"
$script:DataRoot = Join-Path $script:PackageRoot "data"
$script:MySqlData = Join-Path $script:DataRoot "mysql"
$script:ConfigDir = Join-Path $script:DataRoot "config"
$script:LogDir = Join-Path $script:DataRoot "logs"
$script:TempDir = Join-Path $script:DataRoot "temp"
$script:UploadDir = Join-Path $script:DataRoot "upload"
$script:BackupDir = Join-Path $script:PackageRoot "backups"
$script:MySqlIni = Join-Path $script:ConfigDir "my.ini"
$script:DbEnvFile = Join-Path $script:ConfigDir "db.env"
$script:MySqlPidFile = Join-Path $script:ConfigDir "mysql.pid"
$script:AppPidFile = Join-Path $script:ConfigDir "app.pid"
$script:SupervisorPidFile = Join-Path $script:ConfigDir "supervisor.pid"
$script:StopRequestedFile = Join-Path $script:ConfigDir "stop.requested"
$script:AppJar = Join-Path $script:PackageRoot "app\tpjy-1.0.0.jar"

function Ensure-PortableDirectories {
    @(
        $script:MySqlData
        $script:ConfigDir
        $script:LogDir
        $script:TempDir
        $script:UploadDir
        $script:BackupDir
    ) | ForEach-Object {
        if (-not (Test-Path -LiteralPath $_)) {
            New-Item -ItemType Directory -Path $_ -Force | Out-Null
        }
    }
}

function Write-Utf8NoBom {
    param(
        [Parameter(Mandatory = $true)][string]$Path,
        [Parameter(Mandatory = $true)][string]$Content
    )

    $encoding = New-Object System.Text.UTF8Encoding($false)
    [System.IO.File]::WriteAllText($Path, $Content, $encoding)
}

function Write-PortableMySqlConfig {
    param([Parameter(Mandatory = $true)][int]$Port)

    $base = $script:MySqlHome.Replace("\", "/")
    $data = $script:MySqlData.Replace("\", "/")
    $temp = $script:TempDir.Replace("\", "/")
    $log = (Join-Path $script:LogDir "mysql-error.log").Replace("\", "/")
    $pidFile = (Join-Path $script:ConfigDir "mysqld.pid").Replace("\", "/")
    $content = @"
[client]
host=127.0.0.1
port=$Port
protocol=tcp
default-character-set=utf8mb4

[mysqld]
basedir=$base
datadir=$data
tmpdir=$temp
port=$Port
bind-address=127.0.0.1
mysqlx=0
character-set-server=utf8mb4
collation-server=utf8mb4_unicode_ci
default-storage-engine=INNODB
lower_case_table_names=1
max_connections=80
skip-log-bin
log-error=$log
pid-file=$pidFile
"@
    Write-Utf8NoBom -Path $script:MySqlIni -Content $content
}

function Read-PortableDbConfig {
    if (-not (Test-Path -LiteralPath $script:DbEnvFile)) {
        return $null
    }

    $config = @{}
    Get-Content -LiteralPath $script:DbEnvFile -Encoding UTF8 | ForEach-Object {
        if ($_ -match '^\s*([^#][^=]*)=(.*)$') {
            $config[$matches[1].Trim()] = $matches[2].Trim()
        }
    }
    return $config
}

function Write-PortableDbConfig {
    param(
        [Parameter(Mandatory = $true)][string]$AppUser,
        [Parameter(Mandatory = $true)][string]$AppPassword,
        [Parameter(Mandatory = $true)][string]$RootPassword
    )

    $content = @"
# 由首次启动自动生成，请勿删除。删除后现有数据库将无法正常登录。
APP_USER=$AppUser
APP_PASSWORD=$AppPassword
ROOT_PASSWORD=$RootPassword
"@
    Write-Utf8NoBom -Path $script:DbEnvFile -Content $content
}

function New-PortablePassword {
    $alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789"
    $bytes = New-Object byte[] 32
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try {
        $rng.GetBytes($bytes)
    }
    finally {
        $rng.Dispose()
    }

    $builder = New-Object System.Text.StringBuilder
    foreach ($value in $bytes) {
        [void]$builder.Append($alphabet[$value % $alphabet.Length])
    }
    return $builder.ToString()
}

function Test-PortListening {
    param([Parameter(Mandatory = $true)][int]$Port)
    return [bool](Get-NetTCPConnection -State Listen -LocalPort $Port -ErrorAction SilentlyContinue |
        Select-Object -First 1)
}

function Get-PortOwner {
    param([Parameter(Mandatory = $true)][int]$Port)
    $listener = Get-NetTCPConnection -State Listen -LocalPort $Port -ErrorAction SilentlyContinue |
        Select-Object -First 1
    if (-not $listener) {
        return $null
    }
    return Get-CimInstance Win32_Process -Filter "ProcessId=$($listener.OwningProcess)" -ErrorAction SilentlyContinue
}

function Test-PortableMySqlInitialized {
    return Test-Path -LiteralPath (Join-Path $script:MySqlData "mysql.ibd")
}

function Initialize-PortableMySqlData {
    $mysqld = Join-Path $script:MySqlBin "mysqld.exe"
    if (-not (Test-Path -LiteralPath $mysqld)) {
        throw "便携 MySQL 文件不完整，未找到：$mysqld"
    }

    $entries = Get-ChildItem -LiteralPath $script:MySqlData -Force -ErrorAction SilentlyContinue
    if ($entries) {
        throw "MySQL 数据目录非空，但未检测到已初始化的系统表。为避免覆盖数据，已停止启动。请备份并检查 $script:MySqlData"
    }

    Write-Host "首次运行：正在初始化包内 MySQL..."
    & $mysqld "--defaults-file=$script:MySqlIni" --initialize-insecure --console
    if ($LASTEXITCODE -ne 0) {
        throw "MySQL 初始化失败，请查看 $script:LogDir 下的日志。"
    }
}

function New-MySqlClientConfig {
    param(
        [Parameter(Mandatory = $true)][string]$User,
        [AllowEmptyString()][string]$Password = "",
        [Parameter(Mandatory = $true)][int]$Port
    )

    $path = Join-Path $script:ConfigDir ("client-{0}.cnf" -f [Guid]::NewGuid().ToString("N"))
    $content = @"
[client]
host=127.0.0.1
port=$Port
protocol=tcp
user=$User
password=$Password
default-character-set=utf8mb4
"@
    Write-Utf8NoBom -Path $path -Content $content
    return $path
}

function Test-PortableMySqlCredentials {
    param(
        [Parameter(Mandatory = $true)][string]$User,
        [AllowEmptyString()][string]$Password = "",
        [Parameter(Mandatory = $true)][int]$Port
    )

    $clientConfig = New-MySqlClientConfig -User $User -Password $Password -Port $Port
    try {
        & (Join-Path $script:MySqlBin "mysqladmin.exe") "--defaults-extra-file=$clientConfig" `
            "--connect-timeout=2" ping --silent 2>$null | Out-Null
        return ($LASTEXITCODE -eq 0)
    }
    finally {
        Remove-Item -LiteralPath $clientConfig -Force -ErrorAction SilentlyContinue
    }
}

function Invoke-PortableMySqlQuery {
    param(
        [Parameter(Mandatory = $true)][string]$Query,
        [Parameter(Mandatory = $true)][string]$User,
        [AllowEmptyString()][string]$Password = "",
        [Parameter(Mandatory = $true)][int]$Port,
        [string]$Database = "mysql"
    )

    $clientConfig = New-MySqlClientConfig -User $User -Password $Password -Port $Port
    try {
        & (Join-Path $script:MySqlBin "mysql.exe") "--defaults-extra-file=$clientConfig" `
            "--database=$Database" --batch --skip-column-names "--execute=$Query"
        if ($LASTEXITCODE -ne 0) {
            throw "MySQL 命令执行失败。"
        }
    }
    finally {
        Remove-Item -LiteralPath $clientConfig -Force -ErrorAction SilentlyContinue
    }
}

function Start-PortableMySql {
    param(
        [Parameter(Mandatory = $true)][int]$Port,
        [Parameter(Mandatory = $true)][AllowEmptyString()][string]$RootPassword
    )

    if (Test-PortListening -Port $Port) {
        if (Test-PortableMySqlCredentials -User "root" -Password $RootPassword -Port $Port) {
            return $false
        }
        $owner = Get-PortOwner -Port $Port
        throw "端口 $Port 已被其他程序占用（PID $($owner.ProcessId)），请先关闭占用程序。"
    }

    $mysqld = Join-Path $script:MySqlBin "mysqld.exe"
    $stdout = Join-Path $script:LogDir "mysql-console.out.log"
    $stderr = Join-Path $script:LogDir "mysql-console.err.log"
    $process = Start-Process -FilePath $mysqld `
        -ArgumentList "--defaults-file=$script:MySqlIni" `
        -WorkingDirectory $script:MySqlHome `
        -WindowStyle Hidden `
        -RedirectStandardOutput $stdout `
        -RedirectStandardError $stderr `
        -PassThru
    Set-Content -LiteralPath $script:MySqlPidFile -Value $process.Id -Encoding ASCII

    $deadline = (Get-Date).AddSeconds(60)
    while ((Get-Date) -lt $deadline) {
        Start-Sleep -Milliseconds 700
        if ($process.HasExited) {
            throw "MySQL 启动后异常退出。请查看 $script:LogDir\mysql-error.log"
        }
        if (Test-PortableMySqlCredentials -User "root" -Password $RootPassword -Port $Port) {
            return $true
        }
    }
    throw "MySQL 在 60 秒内未就绪。请查看 $script:LogDir\mysql-error.log"
}

function Stop-PortableMySql {
    param(
        [Parameter(Mandatory = $true)][int]$Port,
        [AllowNull()][hashtable]$Config
    )

    if (-not (Test-PortListening -Port $Port)) {
        Remove-Item -LiteralPath $script:MySqlPidFile -Force -ErrorAction SilentlyContinue
        return
    }
    if (-not $Config -or -not $Config.ContainsKey("ROOT_PASSWORD")) {
        throw "MySQL 正在运行，但缺少数据库管理密码，无法安全停止。"
    }

    $clientConfig = New-MySqlClientConfig -User "root" -Password $Config["ROOT_PASSWORD"] -Port $Port
    try {
        & (Join-Path $script:MySqlBin "mysqladmin.exe") "--defaults-extra-file=$clientConfig" shutdown
        if ($LASTEXITCODE -ne 0) {
            throw "MySQL 正常关闭失败。"
        }
    }
    finally {
        Remove-Item -LiteralPath $clientConfig -Force -ErrorAction SilentlyContinue
    }

    $deadline = (Get-Date).AddSeconds(30)
    while ((Get-Date) -lt $deadline) {
        if (-not (Test-PortListening -Port $Port)) {
            Remove-Item -LiteralPath $script:MySqlPidFile -Force -ErrorAction SilentlyContinue
            return
        }
        Start-Sleep -Milliseconds 500
    }
    throw "MySQL 关闭超时，数据目录未删除。请查看 $script:LogDir\mysql-error.log"
}

function Test-AppReady {
    param([Parameter(Mandatory = $true)][int]$Port)
    try {
        $response = Invoke-WebRequest -Uri "http://127.0.0.1:$Port/login" -UseBasicParsing -TimeoutSec 3
        return ($response.StatusCode -eq 200)
    }
    catch {
        return $false
    }
}

function Start-PortableApplication {
    param(
        [Parameter(Mandatory = $true)][int]$Port,
        [Parameter(Mandatory = $true)][int]$MySqlPort,
        [Parameter(Mandatory = $true)][hashtable]$DbConfig
    )

    if (Test-PortListening -Port $Port) {
        if (Test-AppReady -Port $Port) {
            return $false
        }
        $owner = Get-PortOwner -Port $Port
        throw "端口 $Port 已被其他程序占用（PID $($owner.ProcessId)），请使用 -Port 8090 启动。"
    }
    if (-not (Test-Path -LiteralPath $script:AppJar)) {
        throw "未找到应用程序：$script:AppJar"
    }
    $javaExe = Join-Path $script:PackageRoot "runtime\jre\bin\java.exe"
    $pythonExe = Join-Path $script:PackageRoot "python\python.exe"
    if (-not (Test-Path -LiteralPath $javaExe)) {
        throw "包内 Java 17 运行时缺失：$javaExe"
    }
    if (-not (Test-Path -LiteralPath $pythonExe)) {
        throw "包内 Python 运行时缺失：$pythonExe"
    }

    $ffmpeg = Join-Path $script:PackageRoot "ffmpeg\ffmpeg.exe"
    $ffmpegZip = Join-Path $script:PackageRoot "ffmpeg\ffmpeg.zip"
    if (-not (Test-Path -LiteralPath $ffmpeg) -and (Test-Path -LiteralPath $ffmpegZip)) {
        Write-Host "首次运行：正在解压包内 ffmpeg..."
        Expand-Archive -LiteralPath $ffmpegZip -DestinationPath (Join-Path $script:PackageRoot "ffmpeg") -Force
    }

    $env:TPJY_DB_USER = $DbConfig["APP_USER"]
    $env:TPJY_DB_PASSWORD = $DbConfig["APP_PASSWORD"]
    $env:FFMPEG_PATH = $ffmpeg
    $env:PYTHONUTF8 = "1"
    $env:PYTHONIOENCODING = "utf-8"
    $env:PYTHONNOUSERSITE = "1"

    $jdbc = "jdbc:mysql://127.0.0.1:$MySqlPort/tpjy?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true"
    $args = @(
        "-jar"
        $script:AppJar
        "--server.port=$Port"
        "--server.address=0.0.0.0"
        "--spring.datasource.url=$jdbc"
        "--app.video-dir=$script:UploadDir\video"
        "--app.frame-dir=$script:UploadDir\frame"
        "--app.ffmpeg-path=$ffmpeg"
        "--app.ocr-python-path=$pythonExe"
        "--app.ocr-worker-path=$script:PackageRoot\scripts\local_ocr_worker.py"
        "--app.speech-python-path=$pythonExe"
        "--app.speech-worker-path=$script:PackageRoot\scripts\local_speech_worker.py"
        "--app.speech-model-path=$script:PackageRoot\models\vosk-model-small-cn-0.22"
    )
    $stdout = Join-Path $script:LogDir "app.out.log"
    $stderr = Join-Path $script:LogDir "app.err.log"
    $process = Start-Process -FilePath $javaExe `
        -ArgumentList $args `
        -WorkingDirectory $script:PackageRoot `
        -WindowStyle Hidden `
        -RedirectStandardOutput $stdout `
        -RedirectStandardError $stderr `
        -PassThru
    Set-Content -LiteralPath $script:AppPidFile -Value $process.Id -Encoding ASCII

    $deadline = (Get-Date).AddSeconds(90)
    while ((Get-Date) -lt $deadline) {
        Start-Sleep -Milliseconds 800
        if ($process.HasExited) {
            throw "应用启动后异常退出。请查看 $script:LogDir\app.out.log 和 app.err.log"
        }
        if (Test-AppReady -Port $Port) {
            return $true
        }
    }
    throw "应用在 90 秒内未就绪。请查看 $script:LogDir\app.out.log 和 app.err.log"
}

function Stop-PortableApplication {
    if (-not (Test-Path -LiteralPath $script:AppPidFile)) {
        return
    }

    $processId = [int](Get-Content -LiteralPath $script:AppPidFile -Raw).Trim()
    $processInfo = Get-CimInstance Win32_Process -Filter "ProcessId=$processId" -ErrorAction SilentlyContinue
    if ($processInfo -and $processInfo.CommandLine -and
        $processInfo.CommandLine.Contains($script:AppJar)) {
        Stop-Process -Id $processId -Force -ErrorAction SilentlyContinue
        Wait-Process -Id $processId -Timeout 15 -ErrorAction SilentlyContinue
    }
    Remove-Item -LiteralPath $script:AppPidFile -Force -ErrorAction SilentlyContinue
}

function Stop-PortableSupervisor {
    if (-not (Test-Path -LiteralPath $script:SupervisorPidFile)) {
        return
    }

    try {
        $supervisorId = [int](Get-Content -LiteralPath $script:SupervisorPidFile -Raw).Trim()
        $processInfo = Get-CimInstance Win32_Process -Filter "ProcessId=$supervisorId" -ErrorAction SilentlyContinue
        if ($processInfo -and $processInfo.CommandLine -and
            $processInfo.CommandLine.Contains("start-portable.ps1") -and
            $processInfo.CommandLine.Contains($script:PackageRoot)) {
            Stop-Process -Id $supervisorId -Force -ErrorAction SilentlyContinue
            Wait-Process -Id $supervisorId -Timeout 10 -ErrorAction SilentlyContinue
        }
    }
    finally {
        Remove-Item -LiteralPath $script:SupervisorPidFile -Force -ErrorAction SilentlyContinue
    }
}
