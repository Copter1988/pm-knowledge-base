package com.tpjy.service.speech;

import com.tpjy.config.AppProps;
import com.tpjy.dto.RecognitionResult;
import com.tpjy.dto.RecordingTimeResult;

import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Date;

/**
 * 合并录制时间来源：
 * 人工确认 > 人声识别 > 视频文件名 > 视频元数据。
 */
public class RecordingTimeService {

    private final LocalSpeechRecognitionService speechService;

    public RecordingTimeService(LocalSpeechRecognitionService speechService) {
        this.speechService = speechService;
    }

    public RecordingTimeResult resolve(File video, String originalName, Date metadataFallback) {
        LocalDateTime filename = ChineseDateTimeParser.parseFilename(originalName);
        if (filename == null && video != null) {
            filename = ChineseDateTimeParser.parseFilename(video.getName());
        }
        LocalDateTime fallback = filename;
        if (fallback == null && metadataFallback != null) {
            fallback = toLocalDateTime(metadataFallback);
        }

        LocalSpeechRecognitionService.Result speech = speechService.recognize(video);
        LocalDate speechDate = null;
        String speechText = speech.isAvailable() ? speech.getText() : null;
        if (speech.isAvailable() && speechText != null) {
            speechDate = ChineseDateTimeParser.parseDate(speechText,
                    fallback == null ? LocalDate.now() : fallback.toLocalDate());
        }

        RecordingTimeResult result = new RecordingTimeResult();
        result.setSpeechText(speechText);
        result.setSpeechRecognized(speechDate != null);
        result.setRawText(speechText);

        LocalDateTime finalTime;
        String source;
        if (speechDate != null) {
            LocalTime speechTime = ChineseDateTimeParser.parseTime(speechText);
            if (speechTime != null) {
                finalTime = LocalDateTime.of(speechDate, speechTime);
                source = "人声识别";
            } else if (filename != null) {
                LocalDate filenameDate = filename.toLocalDate();
                if (filenameDate.equals(speechDate)) {
                    finalTime = LocalDateTime.of(speechDate, filename.toLocalTime());
                    source = "人声识别 + 文件名补全时间";
                } else {
                    // 按业务规则，人声日期优先；文件名只负责补足时分秒。
                    finalTime = LocalDateTime.of(speechDate, filename.toLocalTime());
                    source = "人声识别 + 文件名补全时间";
                    result.setWarning("人声日期 " + speechDate + " 与文件名日期 "
                            + filenameDate + " 不一致，已采用人声识别日期，请人工确认");
                }
            } else if (fallback != null) {
                finalTime = LocalDateTime.of(speechDate, fallback.toLocalTime());
                source = "人声识别 + 视频元数据补全时间";
            } else {
                finalTime = LocalDateTime.of(speechDate, LocalTime.MIDNIGHT);
                source = "人声识别（缺具体时间）";
            }
        } else if (filename != null) {
            finalTime = filename;
            source = speech.isAvailable()
                    ? "文件名（未识别人声日期）"
                    : "文件名（本地语音不可用）";
            if (speech.isAvailable()) {
                result.setWarning("本地语音未识别到日期，采用视频文件名时间，请人工确认");
            } else {
                result.setWarning(speech.getError() + "，采用视频文件名时间，请人工确认");
            }
        } else if (fallback != null) {
            finalTime = fallback;
            source = "视频元数据/上传时间";
            result.setWarning("未识别到人声日期且文件名中没有时间，采用视频元数据/上传时间，请人工补录");
        } else {
            finalTime = LocalDateTime.now();
            source = "系统当前时间";
            result.setWarning("未能识别录制时间，已使用系统当前时间，请人工确认");
        }

        result.setDateTime(ChineseDateTimeParser.toDate(finalTime));
        result.setText(format(finalTime));
        result.setSource(source);
        result.setOriginalText(result.getText());
        result.setOriginalSource(source);
        return result;
    }

    /** 将识别结果写入 RecognitionResult，便于核对页和后续落库。 */
    public void apply(RecognitionResult target, RecordingTimeResult recording) {
        if (target == null || recording == null) {
            return;
        }
        target.setRecordingTime(recording.getText());
        target.setRecordingTimeSource(recording.getSource());
        target.setRecordingTimeRawText(recording.getRawText());
        target.setRecordingTimeOriginal(recording.getOriginalText());
        target.setRecordingTimeWarning(recording.getWarning());
        if (recording.getWarning() != null && !recording.getWarning().trim().isEmpty()) {
            target.addAlert("RECORDING_TIME_WARNING", "WARN", recording.getWarning(), null);
        }
        if (!recording.isSpeechRecognized() && recording.getSpeechText() != null
                && !recording.getSpeechText().trim().isEmpty()) {
            target.addAlert("SPEECH_DATE_UNPARSED", "INFO",
                    "本地语音识别到文字，但未能解析出完整日期：" + recording.getSpeechText(), null);
        }
    }

    private static LocalDateTime toLocalDateTime(Date value) {
        if (value == null) {
            return null;
        }
        return LocalDateTime.ofInstant(value.toInstant(), java.time.ZoneId.systemDefault());
    }

    public static String format(LocalDateTime value) {
        return value == null ? null : value.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
}
