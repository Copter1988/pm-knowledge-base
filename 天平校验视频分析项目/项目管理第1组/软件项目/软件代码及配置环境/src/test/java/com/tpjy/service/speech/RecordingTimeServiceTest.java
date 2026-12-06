package com.tpjy.service.speech;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tpjy.config.AppProps;
import com.tpjy.dto.RecordingTimeResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.File;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecordingTimeServiceTest {

    @Test
    @DisplayName("人声只提供日期时用文件名补全时分")
    void combinesSpeechDateWithFilenameTime() {
        RecordingTimeService service = new RecordingTimeService(
                new FakeSpeechService("二 零 二 六年 十一月 二十四日"));

        RecordingTimeResult result = service.resolve(
                new File("VID_20261124_162631.mp4"),
                "VID_20261124_162631.mp4", null);

        assertEquals("2026-11-24 16:26:31", result.getText());
        assertEquals("人声识别 + 文件名补全时间", result.getSource());
        assertEquals("二 零 二 六年 十一月 二十四日", result.getRawText());
    }

    @Test
    @DisplayName("人声日期与文件名冲突时优先人声，并标记需要人工确认")
    void speechDateWinsButRequiresConfirmation() {
        RecordingTimeService service = new RecordingTimeService(
                new FakeSpeechService("2026年11月25日"));

        RecordingTimeResult result = service.resolve(
                new File("VID_20261124_164748.mp4"),
                "VID_20261124_164748.mp4", null);

        assertEquals("2026-11-25 16:47:48", result.getText());
        assertTrue(result.getSource().contains("人声"));
        assertTrue(result.getWarning().contains("冲突"));
        assertTrue(result.isSpeechDateConflict());
    }

    private static final class FakeSpeechService extends LocalSpeechRecognitionService {
        private final String text;

        private FakeSpeechService(String text) {
            super(AppProps.defaults(), new ObjectMapper());
            this.text = text;
        }

        @Override
        public Result recognize(File video) {
            return Result.available(text);
        }
    }
}
