#!/usr/bin/env python
"""Offline Chinese speech bridge for recording-date recognition.

The Java process sends a JSON request on stdin.  Only the first few seconds
of the video's audio are decoded with ffmpeg and passed to a local Vosk model.
No network access is used at runtime.
"""

import json
import io
import os
import subprocess
import sys
import wave
import warnings

warnings.filterwarnings("ignore")


def fail(message):
    print(json.dumps({"ok": False, "error": str(message)}, ensure_ascii=False))
    return 0


def main():
    try:
        request = json.load(sys.stdin)
        video_path = request.get("videoPath")
        ffmpeg_path = request.get("ffmpegPath") or "ffmpeg"
        model_path = request.get("modelPath")
        max_seconds = float(request.get("maxSeconds") or 30)
        sample_rate = int(request.get("sampleRate") or 16000)

        if not video_path or not os.path.isfile(video_path):
            return fail("视频文件不存在")
        if not model_path or not os.path.isdir(model_path):
            return fail("本地中文语音模型不存在：" + str(model_path))

        try:
            import vosk
        except Exception as exc:
            return fail("未安装本地语音组件 vosk：" + str(exc))

        # Vosk writes native diagnostics to stderr. Keep stdout machine-readable.
        try:
            vosk.SetLogLevel(-1)
        except Exception:
            pass

        command = [
            ffmpeg_path, "-hide_banner", "-loglevel", "error",
            "-i", video_path, "-t", str(max_seconds), "-vn",
            "-ac", "1", "-ar", str(sample_rate),
            "-f", "wav", "pipe:1",
        ]
        decoded = subprocess.run(
            command, stdout=subprocess.PIPE, stderr=subprocess.PIPE,
            timeout=max(15, max_seconds + 20), check=False,
        )
        if decoded.returncode != 0:
            error = decoded.stderr.decode("utf-8", errors="replace").strip()
            return fail("ffmpeg 提取音频失败：" + (error or "未知错误"))
        if not decoded.stdout:
            return fail("视频没有可用音轨")

        model = vosk.Model(model_path)
        recognizer = vosk.KaldiRecognizer(model, sample_rate)
        recognizer.SetWords(True)

        # Vosk accepts raw PCM frames, so strip the WAV header first.
        wave_input = wave.open(io.BytesIO(decoded.stdout), "rb")
        if wave_input.getframerate() != sample_rate or wave_input.getnchannels() != 1:
            return fail("音频格式不符合 16 kHz 单声道要求")
        total_frames = 0
        chunk_size = 4096
        pieces = []
        while True:
            chunk = wave_input.readframes(chunk_size)
            if not chunk:
                break
            total_frames += len(chunk) // 2
            if recognizer.AcceptWaveform(chunk):
                text = json.loads(recognizer.Result()).get("text", "")
                if text.strip():
                    pieces.append(text.strip())
        wave_input.close()
        final_text = json.loads(recognizer.FinalResult()).get("text", "")
        if final_text.strip():
            pieces.append(final_text.strip())

        text = "".join(pieces)
        print(json.dumps({
            "ok": True,
            "text": text,
            "segments": pieces,
            "audioSeconds": round(total_frames / float(sample_rate), 2),
        }, ensure_ascii=False))
        return 0
    except subprocess.TimeoutExpired:
        return fail("提取音频超时")
    except Exception as exc:
        return fail(exc)


if __name__ == "__main__":
    sys.exit(main())
