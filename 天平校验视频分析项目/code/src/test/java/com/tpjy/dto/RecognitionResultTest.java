package com.tpjy.dto;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecognitionResultTest {

    @Test
    @DisplayName("所选天平与视频内天平卡一致：不产生阻断")
    void matchingBalanceAllowed() {
        RecognitionResult result = new RecognitionResult();
        result.setEffectivePersonName("李一");
        result.setEffectiveBalanceCode("F001");

        result.checkSelectedBalance("F001");

        assertFalse(result.hasAlert("BALANCE_MISMATCH"));
        assertTrue(result.canCreateRecord());
    }

    @Test
    @DisplayName("所选天平与视频内天平卡不一致：产生阻断并写明编号")
    void mismatchedBalanceBlocked() {
        RecognitionResult result = new RecognitionResult();
        result.setEffectivePersonName("李一");
        result.setEffectiveBalanceCode("F001");

        result.checkSelectedBalance("F002");

        assertTrue(result.hasAlert("BALANCE_MISMATCH"));
        assertFalse(result.canCreateRecord());
        assertTrue(result.getBlockingMessage().contains("F002"));
        assertTrue(result.getBlockingMessage().contains("F001"));
    }

    @Test
    @DisplayName("铭牌规格与所选天平不一致时阻断，覆盖重复 F002 卡号场景")
    void nameplateMismatchBlocked() {
        RecognitionResult result = new RecognitionResult();
        result.setEffectivePersonName("李一");
        result.setEffectiveBalanceCode("F002");
        result.addAlert("BALANCE_NAMEPLATE_MISMATCH", "ERROR",
                "铭牌量程与数据库不一致", null);

        assertFalse(result.canCreateRecord());
    }
}
