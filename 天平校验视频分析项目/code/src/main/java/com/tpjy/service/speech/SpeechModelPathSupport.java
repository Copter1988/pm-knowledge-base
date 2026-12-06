package com.tpjy.service.speech;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Vosk 的 Windows 原生库不能可靠打开含中文的模型路径。
 * 在项目安装目录含中文时，把模型复制到纯 ASCII 的本机缓存目录。
 */
final class SpeechModelPathSupport {

    private SpeechModelPathSupport() {
    }

    static File resolve(File configuredModel) {
        if (configuredModel == null || !configuredModel.isDirectory()) {
            return configuredModel;
        }
        Path source = configuredModel.toPath().toAbsolutePath().normalize();
        if (isAscii(source.toString())) {
            return source.toFile();
        }
        for (Path root : candidateRoots()) {
            try {
                return prepareToCache(configuredModel, root).toFile();
            } catch (Exception e) {
                System.err.println("Vosk 模型复制到纯英文路径失败（" + root + "）："
                        + e.getMessage());
            }
        }
        System.err.println("Vosk 模型路径仍含非 ASCII 字符，语音识别可能失败：" + source);
        return source.toFile();
    }

    static Path prepareToCache(File configuredModel, Path cacheRoot) throws IOException {
        if (configuredModel == null || !configuredModel.isDirectory()) {
            throw new IOException("Vosk 模型目录不存在：" + configuredModel);
        }
        Path source = configuredModel.toPath().toAbsolutePath().normalize();
        Path root = cacheRoot.toAbsolutePath().normalize();
        if (!isAscii(root.toString())) {
            throw new IOException("模型缓存目录不是纯英文路径：" + root);
        }
        Path target = root.resolve(source.getFileName().toString()).normalize();
        if (!target.startsWith(root)) {
            throw new IOException("非法模型缓存路径：" + target);
        }
        if (!isComplete(target)) {
            copyDirectory(source, target);
        }
        if (!isComplete(target)) {
            throw new IOException("模型缓存复制不完整：" + target);
        }
        return target;
    }

    private static List<Path> candidateRoots() {
        List<Path> roots = new ArrayList<Path>();
        addIfAscii(roots, System.getenv("PUBLIC"), "TPJY", "models");
        addIfAscii(roots, System.getProperty("user.home"),
                "AppData", "Local", "TPJY", "models");
        addIfAscii(roots, System.getProperty("java.io.tmpdir"), "TPJY", "models");
        // 最后尝试固定的 ASCII 路径；无写权限时会自动跳过。
        roots.add(Paths.get("C:\\tpjy-cache", "models").toAbsolutePath().normalize());
        return roots;
    }

    private static void addIfAscii(List<Path> roots, String base, String... children) {
        if (base == null || base.trim().isEmpty()) {
            return;
        }
        Path path = Paths.get(base);
        for (String child : children) {
            path = path.resolve(child);
        }
        path = path.toAbsolutePath().normalize();
        if (isAscii(path.toString()) && !roots.contains(path)) {
            roots.add(path);
        }
    }

    private static void copyDirectory(Path source, Path target) throws IOException {
        Files.createDirectories(target);
        try (Stream<Path> paths = Files.walk(source)) {
            for (Path path : (Iterable<Path>) paths::iterator) {
                Path relative = source.relativize(path);
                Path destination = target.resolve(relative);
                if (Files.isDirectory(path)) {
                    Files.createDirectories(destination);
                } else {
                    Path parent = destination.getParent();
                    if (parent != null) {
                        Files.createDirectories(parent);
                    }
                    Files.copy(path, destination, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

    private static boolean isComplete(Path model) {
        return Files.isRegularFile(model.resolve("am").resolve("final.mdl"))
                && Files.isRegularFile(model.resolve("conf").resolve("model.conf"));
    }

    private static boolean isAscii(String value) {
        if (value == null) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            if (value.charAt(i) > 127) {
                return false;
            }
        }
        return true;
    }
}
