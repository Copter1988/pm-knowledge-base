package com.tpjy.service.speech;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpeechModelPathSupportTest {

    @TempDir
    Path temp;

    @Test
    void copiesModelFromChinesePathToAsciiCache() throws Exception {
        Path source = temp.resolve("语音模型").resolve("vosk-model-small-cn-0.22");
        Files.createDirectories(source.resolve("am"));
        Files.createDirectories(source.resolve("conf"));
        Files.write(source.resolve("am").resolve("final.mdl"),
                "fake model".getBytes(StandardCharsets.UTF_8));
        Files.write(source.resolve("conf").resolve("model.conf"),
                "sample-rate=16000".getBytes(StandardCharsets.UTF_8));

        Path cache = temp.resolve("ascii-cache");
        Path target = SpeechModelPathSupport.prepareToCache(source.toFile(), cache);

        assertFalse(source.equals(target));
        assertTrue(target.toString().chars().allMatch(c -> c < 128));
        assertTrue(Files.isRegularFile(target.resolve("am").resolve("final.mdl")));
        assertTrue(Files.isRegularFile(target.resolve("conf").resolve("model.conf")));
        assertEquals("fake model",
                new String(Files.readAllBytes(target.resolve("am").resolve("final.mdl")),
                        StandardCharsets.UTF_8));
    }
}
