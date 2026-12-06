package com.tpjy.service.ocr;

import com.tpjy.dto.CardOcrResult;
import com.tpjy.dto.RecognizeOptions;
import com.tpjy.service.frame.Frame;

import java.util.List;

/** 从视频帧中识别印刷文字身份卡，作为二维码识别的降级方案。 */
public interface CardOcrService {

    CardOcrResult recognize(List<Frame> frames, List<String> knownBalanceCodes,
                            String expectedPersonName, RecognizeOptions options);

    /**
     * 只识别人员/天平身份卡，不执行数字示值 OCR。
     * 默认实现兼容旧适配器；本地 RapidOCR 会跳过 readingImages 与 levels。
     */
    default CardOcrResult recognizeIdentity(List<Frame> frames, List<String> knownBalanceCodes,
                                            String expectedPersonName, RecognizeOptions options) {
        return recognize(frames, knownBalanceCodes, expectedPersonName, options);
    }

    String name();
}
