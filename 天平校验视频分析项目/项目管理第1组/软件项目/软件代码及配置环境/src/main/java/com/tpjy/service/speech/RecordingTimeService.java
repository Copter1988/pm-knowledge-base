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
 * 人工确认 > 合法且无冲突的人声识别 > 视频文件名 > 视频元数据。
 * 人声日期与文件名冲突时保留文件名并提示人工确认，避免误识别污染校验日期。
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
        String speechWarning = null;
        String speechText = speech.isAvailable() ? speech.getText() : null;
        if (speech.isAvailable() && speechText != null) {
            speechDate = ChineseDateTimeParser.parseDate(speechText,
                    fallback == null ? LocalDate.now() : fallback.toLocalDate());
            if (speechDate != null && !isPlausibleDate(speechDate)) {
                speechWarning = "人声识别日期 " + speechDate
                        + " 不合理，未自动采用，请人工确认";
                speechDate = null;
            }
        }

        RecordingTimeResult result = new RecordingTimeResult();
        result.setSpeechText(speechText);
        result.setSpeechRecognized(speechDate != null);
        result.setRawText(speechText);
        if (speechWarning != null) {
            result.setWarning(speechWarning);
        }

        LocalDateTime finalTime;
        String source;
        LocalDate filenameDate = filename == null ? null : filename.toLocalDate();
        if (speechDate != null && filenameDate != null
                && !speechDate.equals(filenameDate)) {
            // 文件名是视频拍摄时的可靠日期锚点。人声日期只要冲突就不自动采用，
            // 避免 11-24 被误识别成 11-25 后污染校验日期；原语音文字仍保留供追溯。
            finalTime = filename;
            source = "文件名（人声日期冲突，未自动采用）";
            result.setWarning("人声日期 " + speechDate + " 与文件名日期 "
                    + filenameDate + " 冲突，已保留文件名日期，请人工确认");
        } else if (speechDate != null) {
            LocalTime speechTime = ChineseDateTimeParser.parseTime(speechText);
            if (speechTime != null) {
                finalTime = LocalDateTime.of(speechDate, speechTime);
                source = "人声识别";
            } else if (filename != null) {
                finalTime = LocalDateTime.of(speechDate, filename.toLocalTime());
                source = "人声识别 + 文件名补全时间";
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

    /**
     * 本地语音模型可能把年份或月份听错。这里先做基本范围校验，
     * 再以文件名日期作为冲突锚点；不是用“看起来像日期”替代真实校验。
     */
    private static boolean isPlausibleDate(LocalDate value) {
        if (value == null) {
            return false;
        }
        int year = LocalDate.now().getYear();
        return value.getYear() >= 2000 && value.getYear() <= year + 1
                && !value.isAfter(LocalDate.now().plusDays(31));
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
