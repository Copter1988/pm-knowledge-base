package com.tpjy.dto;

/** 视频录制时间识别结果；dateTime 为系统最终采用的精确到秒的时间。 */
public class RecordingTimeResult {

    private java.util.Date dateTime;
    private String text;
    private String source;
    private String rawText;
    private String speechText;
    private boolean speechRecognized;
    private String warning;
    private String originalText;
    private String originalSource;
    /** 人声日期与文件名日期冲突，需要人工显式确认。 */
    private boolean speechDateConflict;

    public java.util.Date getDateTime() {
        return dateTime;
    }

    public void setDateTime(java.util.Date dateTime) {
        this.dateTime = dateTime;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getRawText() {
        return rawText;
    }

    public void setRawText(String rawText) {
        this.rawText = rawText;
    }

    public String getSpeechText() {
        return speechText;
    }

    public void setSpeechText(String speechText) {
        this.speechText = speechText;
    }

    public boolean isSpeechRecognized() {
        return speechRecognized;
    }

    public void setSpeechRecognized(boolean speechRecognized) {
        this.speechRecognized = speechRecognized;
    }

    public String getWarning() {
        return warning;
    }

    public void setWarning(String warning) {
        this.warning = warning;
    }

    public String getOriginalText() {
        return originalText;
    }

    public void setOriginalText(String originalText) {
        this.originalText = originalText;
    }

    public String getOriginalSource() {
        return originalSource;
    }

    public void setOriginalSource(String originalSource) {
        this.originalSource = originalSource;
    }

    public boolean isSpeechDateConflict() {
        return speechDateConflict;
    }

    public void setSpeechDateConflict(boolean speechDateConflict) {
        this.speechDateConflict = speechDateConflict;
    }
}
