package com.tpjy.dto;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecognizedReadingTest {

    @Test
    @DisplayName("明显串组读数会提示，而不是只显示高 OCR 置信度")
    void flagsLargeNominalMismatch() {
        RecognizedReading reading = new RecognizedReading();
        reading.setSeq(6);
        reading.setLevel("L2");
        reading.setNominal(new BigDecimal("20"));
        reading.setValue(new BigDecimal("200"));
        reading.setAutoRecognized(true);
        reading.setOcrConfidence(0.99);

        reading.evaluateNominalMismatch();

        assertTrue(reading.isNominalMismatch());
        assertTrue(reading.getNominalWarning().contains("标称值 20 g"));
        assertTrue(reading.getNominalWarning().contains("200 g"));
        assertTrue(reading.getNominalWarning().contains("900.0%"));
    }

    @Test
    @DisplayName("正常校准范围内的读数不应误报串组")
    void keepsNormalReadingWithoutMismatch() {
        RecognizedReading reading = new RecognizedReading();
        reading.setSeq(8);
        reading.setLevel("L3");
        reading.setNominal(new BigDecimal("10"));
        reading.setValue(new BigDecimal("10.0001"));

        reading.evaluateNominalMismatch();

        assertFalse(reading.isNominalMismatch());
    }
}
