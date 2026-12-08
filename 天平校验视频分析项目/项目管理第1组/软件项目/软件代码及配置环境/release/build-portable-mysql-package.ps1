param(
    [string]$OutputDir = "E:\天平校验系统交付",
    [string]$PackageName = "天平校验系统_全内置免安装版_V1.0-RC4",
    [string]$JavaHome = "C:\Program Files\Java\jdk-17",
    [string]$BuildCache = (Join-Path $env:TEMP "TPJY-allinone-build-cache"),
    [switch]$RefreshRuntimes
)

$ErrorActionPreference = "Stop"

$currentRelease = [System.IO.Path]::GetFullPath($PSScriptRoot)
$projectRoot = [System.IO.Path]::GetFullPath((Join-Path $currentRelease "..\..\..\.."))
$codeRoot = Join-Path $projectRoot "code"
$templateRoot = Join-Path $currentRelease "portable-mysql-template"
$mysqlSource = "C:\Program Files\MySQL\MySQL Server 8.0"
$appJar = Join-Path $codeRoot "target\tpjy-1.0.0.jar"
$requirements = Join-Path $templateRoot "embedded-python-requirements.txt"
$jreCache = Join-Path $BuildCache "jre"
$pythonCache = Join-Path $BuildCache "python"
$pythonZip = Join-Path $BuildCache "python-3.11.9-embed-amd64.zip"
$stageRoot = Join-Path $OutputDir $PackageName
$zipPath = Join-Path $OutputDir "$PackageName.zip"

foreach ($path in @(
    $currentRelease
    $projectRoot
    $codeRoot
    $templateRoot
    $mysqlSource
    $appJar
    $requirements
    (Join-Path $JavaHome "bin\jlink.exe")
)) {
    if (-not (Test-Path -LiteralPath $path)) {
        throw "构建所需路径不存在：$path"
    }
}

if (-not (Test-Path -LiteralPath $OutputDir)) {
    New-Item -ItemType Directory -Path $OutputDir -Force | Out-Null
}
if (-not (Test-Path -LiteralPath $BuildCache)) {
    New-Item -ItemType Directory -Path $BuildCache -Force | Out-Null
}

if ($RefreshRuntimes) {
    foreach ($runtimePath in @($jreCache, $pythonCache)) {
        if (Test-Path -LiteralPath $runtimePath) {
            $resolvedRuntime = [System.IO.Path]::GetFullPath($runtimePath)
            $resolvedCache = [System.IO.Path]::GetFullPath($BuildCache)
            if (-not $resolvedRuntime.StartsWith($resolvedCache + "\", [StringComparison]::OrdinalIgnoreCase)) {
                throw "拒绝清理构建缓存之外的路径：$resolvedRuntime"
            }
            Remove-Item -LiteralPath $resolvedRuntime -Recurse -Force
        }
    }
}

if (-not (Test-Path -LiteralPath (Join-Path $jreCache "bin\java.exe"))) {
    Write-Host "正在生成内置 Java 17 运行时..."
    & (Join-Path $JavaHome "bin\jlink.exe") `
        --add-modules ALL-MODULE-PATH `
        --output $jreCache `
        --strip-debug `
        --no-header-files `
        --no-man-pages `
        --compress=2
    if ($LASTEXITCODE -ne 0) {
        throw "生成 Java 运行时失败。"
    }
}

if (-not (Test-Path -LiteralPath (Join-Path $pythonCache "python.exe"))) {
    Write-Host "正在准备内置 Python 3.11..."
    if (-not (Test-Path -LiteralPath $pythonZip)) {
        Invoke-WebRequest `
            -Uri "https://www.python.org/ftp/python/3.11.9/python-3.11.9-embed-amd64.zip" `
            -OutFile $pythonZip `
            -UseBasicParsing
    }
    Expand-Archive -LiteralPath $pythonZip -DestinationPath $pythonCache -Force
    $pth = Get-ChildItem -LiteralPath $pythonCache -Filter "python*._pth" | Select-Object -First 1
    if (-not $pth) {
        throw "Python 嵌入包中未找到 _pth 配置文件。"
    }
    [System.IO.File]::WriteAllLines(
        $pth.FullName,
        @("python311.zip", ".", "Lib\site-packages", "import site"),
        (New-Object System.Text.UTF8Encoding($false))
    )
    $sitePackages = Join-Path $pythonCache "Lib\site-packages"
    New-Item -ItemType Directory -Path $sitePackages -Force | Out-Null
    & (Join-Path $codeRoot ".ocr-venv\Scripts\python.exe") -m pip install `
        --target $sitePackages `
        --upgrade `
        --no-cache-dir `
        -r $requirements
    if ($LASTEXITCODE -ne 0) {
        throw "安装嵌入式 Python 依赖失败。"
    }
}

$javaExe = Join-Path $jreCache "bin\java.exe"
$pythonExe = Join-Path $pythonCache "python.exe"
$previousErrorAction = $ErrorActionPreference
$ErrorActionPreference = "Continue"
& $javaExe -version 2>&1 | Out-Null
$javaExitCode = $LASTEXITCODE
$ErrorActionPreference = $previousErrorAction
if ($javaExitCode -ne 0) {
    throw "内置 Java 运行时验证失败。"
}
& $pythonExe -c "import numpy,cv2,rapidocr_onnxruntime,onnxruntime,vosk"
if ($LASTEXITCODE -ne 0) {
    throw "内置 Python 依赖验证失败。"
}

if (Test-Path -LiteralPath $stageRoot) {
    $resolvedOutput = [System.IO.Path]::GetFullPath($OutputDir)
    $resolvedStage = [System.IO.Path]::GetFullPath($stageRoot)
    if (-not $resolvedStage.StartsWith($resolvedOutput + "\", [StringComparison]::OrdinalIgnoreCase)) {
        throw "拒绝清理输出目录之外的路径：$resolvedStage"
    }
    Remove-Item -LiteralPath $resolvedStage -Recurse -Force
}
if (Test-Path -LiteralPath $zipPath) {
    Remove-Item -LiteralPath $zipPath -Force
}

New-Item -ItemType Directory -Path $stageRoot -Force | Out-Null
foreach ($directory in @(
    "app"
    "mysql"
    "runtime"
    "ffmpeg"
    "scripts"
    "models"
    "data\mysql"
    "data\config"
    "data\logs"
    "data\temp"
    "data\upload"
    "backups"
)) {
    New-Item -ItemType Directory -Path (Join-Path $stageRoot $directory) -Force | Out-Null
}

Copy-Item -LiteralPath $appJar -Destination (Join-Path $stageRoot "app\tpjy-1.0.0.jar")
Copy-Item -LiteralPath (Join-Path $currentRelease "ffmpeg\ffmpeg.zip") -Destination (Join-Path $stageRoot "ffmpeg\ffmpeg.zip")
Copy-Item -LiteralPath (Join-Path $currentRelease "ffmpeg\LICENSE") -Destination (Join-Path $stageRoot "ffmpeg\LICENSE")
Copy-Item -LiteralPath (Join-Path $currentRelease "ffmpeg\README.txt") -Destination (Join-Path $stageRoot "ffmpeg\README.txt")

Get-ChildItem -LiteralPath $mysqlSource -Force | ForEach-Object {
    Copy-Item -LiteralPath $_.FullName -Destination (Join-Path $stageRoot "mysql") -Recurse -Force
}
Copy-Item -LiteralPath $jreCache -Destination (Join-Path $stageRoot "runtime") -Recurse -Force
Copy-Item -LiteralPath $pythonCache -Destination $stageRoot -Recurse -Force

$vcRuntimeFiles = @(
    "concrt140.dll"
    "msvcp140.dll"
    "msvcp140_1.dll"
    "msvcp140_2.dll"
    "msvcp140_atomic_wait.dll"
    "msvcp140_codecvt_ids.dll"
    "vccorlib140.dll"
    "vcomp140.dll"
    "vcruntime140.dll"
    "vcruntime140_1.dll"
)
foreach ($runtimeFile in $vcRuntimeFiles) {
    $source = Join-Path $env:WINDIR "System32\$runtimeFile"
    if (Test-Path -LiteralPath $source) {
        Copy-Item -LiteralPath $source -Destination (Join-Path $stageRoot "python\$runtimeFile") -Force
    }
}
$vcNotice = @"
Microsoft Visual C++ Runtime

本目录包含 Microsoft Visual C++ Redistributable 运行库文件，用于确保 OCR 和语音识别组件在没有预装 VC++ 运行库的 Windows 电脑上也能运行。相关文件版权归 Microsoft Corporation 所有，随本应用程序按其可再分发条款一起提供。

参考：
https://learn.microsoft.com/cpp/windows/latest-supported-vc-redist
"@
[System.IO.File]::WriteAllText(
    (Join-Path $stageRoot "python\VC_RUNTIME_NOTICE.txt"),
    $vcNotice,
    (New-Object System.Text.UTF8Encoding($false))
)

Get-ChildItem -LiteralPath $templateRoot -Force |
    Where-Object { $_.Name -ne "launch-portable.vbs" } |
    ForEach-Object {
    Copy-Item -LiteralPath $_.FullName -Destination $stageRoot -Recurse -Force
}

@(
    "local_ocr_worker.py"
    "local_speech_worker.py"
    "test_local_ocr_worker.py"
) | ForEach-Object {
    Copy-Item -LiteralPath (Join-Path $codeRoot "scripts\$_") -Destination (Join-Path $stageRoot "scripts\$_")
}

Copy-Item -LiteralPath (Join-Path $codeRoot "docs\使用说明.md") `
    -Destination (Join-Path $stageRoot "使用说明.md")
Copy-Item -LiteralPath (Join-Path $codeRoot "docs\局域网部署说明.md") `
    -Destination (Join-Path $stageRoot "部署与安全软件说明.md")
Copy-Item -LiteralPath (Join-Path $codeRoot "docs\调试排查清单.md") `
    -Destination (Join-Path $stageRoot "故障排查清单.md")

Copy-Item -LiteralPath (Join-Path $codeRoot "models\vosk-model-small-cn-0.22") -Destination (Join-Path $stageRoot "models") -Recurse -Force

$manifest = @(
    "包名：$PackageName"
    "构建时间：$(Get-Date -Format 'yyyy-MM-dd HH:mm:ss zzz')"
    "应用：tpjy-1.0.0.jar"
    "Java：OpenJDK 17.0.12，包内运行"
    "Python：3.11.9 Embedded，含 RapidOCR、ONNX Runtime、OpenCV、Vosk"
    "MySQL：8.0.44 Community，包内运行"
    "启动方式：隐藏守护进程，Java/MySQL异常退出后自动恢复"
    "视频回放：HEVC/H.265等浏览器不兼容编码自动生成H.264预览"
    "随包文档：使用说明、部署与安全软件说明、故障排查清单"
    "应用端口：8080"
    "内置 MySQL：127.0.0.1:3307"
) -join "`r`n"
[System.IO.File]::WriteAllText(
    (Join-Path $stageRoot "VERSION.txt"),
    $manifest,
    (New-Object System.Text.UTF8Encoding($false))
)

Write-Host "正在压缩全内置安装包：$zipPath"
Compress-Archive -LiteralPath $stageRoot -DestinationPath $zipPath -CompressionLevel Optimal
$hash = Get-FileHash -LiteralPath $zipPath -Algorithm SHA256
[System.IO.File]::WriteAllText(
    "$zipPath.sha256.txt",
    "$($hash.Hash)  $([IO.Path]::GetFileName($zipPath))`r`n",
    (New-Object System.Text.UTF8Encoding($false))
)

Write-Host "构建完成：$zipPath"
Write-Host "压缩包大小：$((Get-Item -LiteralPath $zipPath).Length) bytes"
Write-Host "SHA256：$($hash.Hash)"
