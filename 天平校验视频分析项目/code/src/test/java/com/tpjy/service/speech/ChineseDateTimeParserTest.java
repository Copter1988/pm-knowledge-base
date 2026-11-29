package com.tpjy.service.speech;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ChineseDateTimeParserTest {

    @Test
    @DisplayName("识别带空格的中文语音日期")
    void parsesSpacedChineseDate() {
        assertEquals(LocalDate.of(2026, 11, 24),
                ChineseDateTimeParser.parseDate("二 零 二 六年 十一月 二十四日", null));
    }

    @Test
    @DisplayName("识别阿拉伯数字日期和上午时间")
    void parsesArabicDateAndTime() {
        assertEquals(LocalDate.of(2026, 11, 25),
                ChineseDateTimeParser.parseDate("录制时间2026年11月25日", null));
        assertEquals(10, ChineseDateTimeParser.parseTime("上午十点三十分").getHour());
        assertEquals(30, ChineseDateTimeParser.parseTime("上午十点三十分").getMinute());
    }

    @Test
    @DisplayName("解析 VID_yyyyMMdd_HHmmss 视频文件名")
    void parsesVideoFilename() {
        LocalDateTime value = ChineseDateTimeParser.parseFilename(
                "VID_20261124_164748.mp4");
        assertEquals(LocalDateTime.of(2026, 11, 24, 16, 47, 48), value);
    }

    @Test
    @DisplayName("非法日期返回空而不是采用错误日期")
    void rejectsInvalidDate() {
        assertNull(ChineseDateTimeParser.parseDate("2026年13月40日", null));
    }
}
