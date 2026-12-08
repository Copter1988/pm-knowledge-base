package com.tpjy.service.video;

import com.tpjy.config.AppProps;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 为核对页生成浏览器可播放的 H.264 预览。
 *
 * <p>原始视频仍用于识别、导出和审计；只有浏览器不能直接播放的编码才生成
 * 同名后缀 {@code _playback.mp4} 的预览文件。</p>
 */
@Service
public class VideoPlaybackService {

    private static final Logger log = LoggerFactory.getLogger(VideoPlaybackService.class);
    private static final Pattern VIDEO_CODEC = Pattern.compile("Video:\\s*([^,\\s]+)",
            Pattern.CASE_INSENSITIVE);
    private static final ConcurrentHashMap<String, Object> LOCKS = new ConcurrentHashMap<String, Object>();
    private static final Set<String> PREPARING = ConcurrentHashMap.newKeySet();

    private final AppProps props;

    public VideoPlaybackService(AppProps props) {
        this.props = props;
    }

    public String playbackUrlForStoredPath(String storedPath) {
        File original = resolveStoredFile(storedPath);
        return playbackUrlForFile(original);
    }

    /**
     * 上传完成后立即在后台准备预览，避免识别结束进入核对页时才开始转码。
     */
    public void startPreparing(File original) {
        if (original == null || !original.isFile()) {
            return;
        }
        String key = lockKey(original);
        if (!PREPARING.add(key)) {
            return;
        }
        CompletableFuture.runAsync(new Runnable() {
            @Override
            public void run() {
                try {
                    preparePlayback(original);
                } catch (Exception e) {
                    log.warn("后台生成视频预览失败，核对页将退回原视频：{}",
                            original.getAbsolutePath(), e);
                } finally {
                    PREPARING.remove(key);
                }
            }
        });
    }

    public String playbackUrlForFile(File original) {
        if (original == null || !original.isFile()) {
            return null;
        }
        try {
            return urlFor(preparePlayback(original));
        } catch (Exception e) {
            log.error("生成浏览器回放视频失败，退回原视频：{}", original.getAbsolutePath(), e);
            return urlFor(original);
        }
    }

    public File preparePlayback(File original) throws IOException, InterruptedException {
        if (original == null || !original.isFile()) {
            return null;
        }
        File preview = previewFile(original);
        Object lock = LOCKS.computeIfAbsent(lockKey(original), key -> new Object());
        synchronized (lock) {
            if (preview.isFile() && preview.length() > 0
                    && preview.lastModified() >= original.lastModified()) {
                return preview;
            }
            String codec = detectCodec(original);
            if (isBrowserCompatible(original, codec)) {
                return original;
            }

            log.info("正在生成浏览器回放预览 codec={} source={}", codec, original.getAbsolutePath());
            File partial = new File(preview.getParentFile(), preview.getName() + ".partial");
            File processLog = new File(preview.getParentFile(), preview.getName() + ".log");
            ProcessBuilder builder = new ProcessBuilder(
                    props.getFfmpegPath(),
                    "-y",
                    "-nostdin",
                    "-hide_banner",
                    "-loglevel", "error",
                    "-i", original.getAbsolutePath(),
                    "-map", "0:v:0",
                    "-map", "0:a?",
                    "-vf", "scale=1280:-2,fps=15",
                    "-c:v", "libx264",
                    "-preset", "ultrafast",
                    "-crf", "28",
                    "-pix_fmt", "yuv420p",
                    "-c:a", "aac",
                    "-b:a", "64k",
                    "-movflags", "+faststart",
                    "-map_metadata", "-1",
                    partial.getAbsolutePath());
            builder.redirectErrorStream(true);
            builder.redirectOutput(processLog);
            try {
                Process process = builder.start();
                boolean finished = process.waitFor(10, TimeUnit.MINUTES);
                if (!finished) {
                    process.destroyForcibly();
                    throw new IOException("浏览器回放视频生成超时");
                }
                if (process.exitValue() != 0) {
                    throw new IOException("浏览器回放视频生成失败：" + readTail(processLog));
                }
                Files.move(partial.toPath(), preview.toPath(),
                        StandardCopyOption.REPLACE_EXISTING);
                return preview;
            } catch (Exception e) {
                Files.deleteIfExists(partial.toPath());
                throw e;
            } finally {
                Files.deleteIfExists(processLog.toPath());
            }
        }
    }

    public File resolveStoredFile(String storedPath) {
        if (storedPath == null || storedPath.trim().isEmpty()) {
            return null;
        }
        Path normalizedPath = Paths.get(storedPath).normalize();
        if (!normalizedPath.isAbsolute()) {
            normalizedPath = Paths.get(System.getProperty("user.dir"))
                    .resolve(normalizedPath).normalize();
        }
        if (Files.isRegularFile(normalizedPath)) {
            return normalizedPath.toFile();
        }

        String normalized = storedPath.replace('\\', '/');
        int videoIndex = normalized.lastIndexOf("/video/");
        if (videoIndex >= 0) {
            String suffix = normalized.substring(videoIndex + "/video/".length());
            Path fallback = Paths.get(props.getVideoDir()).toAbsolutePath().normalize()
                    .resolve(suffix).normalize();
            if (Files.isRegularFile(fallback)) {
                return fallback.toFile();
            }
        }
        return normalizedPath.toFile();
    }

    public String urlFor(File videoFile) {
        if (videoFile == null) {
            return null;
        }
        Path base = Paths.get(props.getVideoDir()).toAbsolutePath().normalize();
        Path file = videoFile.toPath().toAbsolutePath().normalize();
        if (!file.startsWith(base)) {
            return "/upload/video/" + videoFile.getName();
        }
        String relative = base.relativize(file).toString().replace('\\', '/');
        return "/upload/video/" + relative;
    }

    public static File previewFile(File original) {
        String name = original.getName();
        int dot = name.lastIndexOf('.');
        String base = dot > 0 ? name.substring(0, dot) : name;
        return new File(original.getParentFile(), base + "_playback.mp4");
    }

    private String lockKey(File file) {
        return file.getAbsolutePath().toLowerCase(Locale.ROOT);
    }

    private boolean isBrowserCompatible(File file, String codec) {
        String extension = extensionOf(file.getName());
        if (".mp4".equals(extension) || ".m4v".equals(extension)) {
            return "h264".equals(codec) || "avc1".equals(codec);
        }
        if (".webm".equals(extension)) {
            return "vp8".equals(codec) || "vp9".equals(codec) || "av1".equals(codec);
        }
        return false;
    }

    private String detectCodec(File source) {
        try {
            Process process = new ProcessBuilder(props.getFfmpegPath(), "-hide_banner", "-i",
                    source.getAbsolutePath())
                    .redirectErrorStream(true)
                    .start();
            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append('\n');
                }
            }
            process.waitFor(20, TimeUnit.SECONDS);
            Matcher matcher = VIDEO_CODEC.matcher(output.toString());
            return matcher.find() ? matcher.group(1).toLowerCase(Locale.ROOT) : "";
        } catch (Exception e) {
            log.warn("无法探测视频编码，将生成通用预览：{}", source.getAbsolutePath(), e);
            return "";
        }
    }

    private String extensionOf(String name) {
        int dot = name.lastIndexOf('.');
        return dot >= 0 ? name.substring(dot).toLowerCase(Locale.ROOT) : "";
    }

    private String readTail(File file) {
        if (!file.isFile()) {
            return "无 ffmpeg 输出";
        }
        try (FileInputStream input = new FileInputStream(file)) {
            long start = Math.max(0, file.length() - 2000);
            input.getChannel().position(start);
            byte[] bytes = new byte[(int) (file.length() - start)];
            int count = input.read(bytes);
            return new String(bytes, 0, Math.max(0, count), StandardCharsets.UTF_8).trim();
        } catch (Exception ignored) {
            return "无法读取 ffmpeg 输出";
        }
    }
}
