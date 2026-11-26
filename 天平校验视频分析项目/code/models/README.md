# Vosk 中文离线语音模型

目录 `vosk-model-small-cn-0.22/` 来自 Vosk 官方中文小模型，用于只识别视频开头
人声中的录制日期。模型完全在本机运行，不会上传音频或视频。

上游模型页面：

```text
https://alphacephei.com/vosk/models
```

安装 Python 依赖：

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\setup-local-speech.ps1
```

如果重新部署到另一台电脑，需要连同本目录一起复制；它不是 Java JAR 的一部分。
