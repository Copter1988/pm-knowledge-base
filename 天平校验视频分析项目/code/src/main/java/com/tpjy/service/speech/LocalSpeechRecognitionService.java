package com.tpjy.service.speech;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tpjy.config.AppProps;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

/** 通过本地 Python/Vosk 子进程识别视频开头的普通话日期。 */
public class LocalSpeechRecognitionService {

    private final AppProps props;
    private final ObjectMapper mapper;

    public LocalSpeechRecognitionService(AppProps props, ObjectMapper mapper) {
        this.props = props;
        this.mapper = mapper;
    }

    public Result recognize(File video) {
        if (!props.isSpeechRecognitionEnabled() || video == null || !video.isFile()) {
            return Result.unavailable("未启用视频录制时间语音识别");
        }
        File python = new File(props.getSpeechPythonPath());
        File worker = new File(props.getSpeechWorkerPath());
        File model = new File(props.getSpeechModelPath());
        if (!python.isFile() || !worker.isFile() || !model.isDirectory()) {
            String error = "本地语音组件未安装或模型文件不存在（python="
                    + python.getAbsolutePath() + "，worker=" + worker.getAbsolutePath()
                    + "，model=" + model.getAbsolutePath() + "）";
            System.err.println(error);
            return Result.unavailable(error);
        }
        try {
            Map<String, Object> request = new LinkedHashMap<String, Object>();
            request.put("videoPath", video.getAbsolutePath());
            request.put("ffmpegPath", props.getFfmpegPath());
            // Vosk's native Windows loader does not accept non-ASCII absolute paths.
            // Send a path relative to the current project directory instead.
            request.put("modelPath", workerModelPath(model));
            request.put("maxSeconds", props.getSpeechMaxSeconds());
            request.put("sampleRate", 16000);

            ProcessBuilder pb = new ProcessBuilder(python.getAbsolutePath(), worker.getAbsolutePath());
            pb.redirectErrorStream(true);
            pb.environment().put("PYTHONIOENCODING", "UTF-8");
            pb.directory(new File(".").getAbsoluteFile());
            Process process = pb.start();
            OutputStream input = process.getOutputStream();
            try {
                input.write(mapper.writeValueAsString(request).getBytes(StandardCharsets.UTF_8));
            } finally {
                input.close();
            }

            FutureTask<String> reader = new FutureTask<String>(new Callable<String>() {
                @Override
                public String call() throws Exception {
                    return readAll(process.getInputStream());
                }
            });
            new Thread(reader, "local-speech-reader").start();
            boolean finished = process.waitFor(
                    Math.max(10, props.getSpeechTimeoutSeconds()), TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return Result.unavailable("本地语音识别超时");
            }
            String output = reader.get(5, TimeUnit.SECONDS);
            String payload = lastJsonLine(output);
            if (payload == null) {
                return Result.unavailable("本地语音模型没有返回结果");
            }
            JsonNode root = mapper.readTree(payload);
            if (!root.path("ok").asBoolean(false)) {
                String error = root.path("error").asText("本地语音识别失败");
                System.err.println("本地语音识别未返回结果：" + error);
                return Result.unavailable(error);
            }
            Result result = Result.available(root.path("text").asText(""));
            result.audioSeconds = root.path("audioSeconds").asDouble(0);
            return result;
        } catch (Exception e) {
            System.err.println("本地语音识别失败：" + e.getMessage());
            return Result.unavailable("本地语音识别失败：" + e.getMessage());
        }
    }

    private static String readAll(InputStream in) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int n;
        while ((n = in.read(buffer)) > 0) {
            out.write(buffer, 0, n);
        }
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }

    private static String workerModelPath(File model) {
        if (!model.isAbsolute()) {
            return model.getPath();
        }
        try {
            java.nio.file.Path cwd = new File(".").getAbsoluteFile().toPath().normalize();
            java.nio.file.Path relative = cwd.relativize(model.toPath().toAbsolutePath().normalize());
            String value = relative.toString();
            return value.startsWith("..") ? model.getAbsolutePath() : value;
        } catch (RuntimeException e) {
            return model.getPath();
        }
    }

    private static String lastJsonLine(String output) {
        String[] lines = output.split("\\r?\\n");
        for (int i = lines.length - 1; i >= 0; i--) {
            String line = lines[i].trim();
            if (line.startsWith("{") && line.endsWith("}")) {
                return line;
            }
        }
        return null;
    }

    public static final class Result {
        private final boolean available;
        private final String text;
        private final String error;
        private double audioSeconds;

        private Result(boolean available, String text, String error) {
            this.available = available;
            this.text = text;
            this.error = error;
        }

        public static Result available(String text) {
            return new Result(true, text == null ? "" : text.trim(), null);
        }

        public static Result unavailable(String error) {
            return new Result(false, null, error);
        }

        public boolean isAvailable() {
            return available;
        }

        public String getText() {
            return text;
        }

        public String getError() {
            return error;
        }

        public double getAudioSeconds() {
            return audioSeconds;
        }
    }
}
