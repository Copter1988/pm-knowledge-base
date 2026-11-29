$ErrorActionPreference = "Stop"
$root = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot ".."))
$python = Join-Path $root ".ocr-venv\Scripts\python.exe"
$requirements = Join-Path $PSScriptRoot "requirements-speech.txt"
$model = Join-Path $root "models\vosk-model-small-cn-0.22"

if (-not (Test-Path -LiteralPath $python)) {
    throw "Python environment not found. Run scripts\setup-local-ocr.ps1 first."
}
if (-not (Test-Path -LiteralPath $model)) {
    throw "Speech model not found: $model"
}

& $python -m pip install -r $requirements
if ($LASTEXITCODE -ne 0) {
    throw "Speech dependency installation failed."
}
& $python -c "import vosk; print('Vosk OK')"
if ($LASTEXITCODE -ne 0) {
    throw "Vosk import check failed."
}
Write-Host "Local speech recognition is ready."
