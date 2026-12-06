package com.tpjy.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * 一条校验记录的完整详情（页面详情页 / PDF 导出 / 命令行输出共用同一份模型）。
 *
 * <p>测量时间随每次示值保留，并在新的记录表式 PDF 中展示。
 */
public class RecordDetail {

    private Long recordId;
    private String recordNo;
    private String videoNo;
    private String person;
    private String balanceCode;
    private String dept;
    private String uniqueNo;
    /** 砝码盒唯一号。 */
    private String weightBoxNo;
    /** 形如 Max 220 g · d 0.1 mg。 */
    private String rangeText;
    private String precisionText;
    private String checkDate;
    /** 视频录制时间（最终确认值）。 */
    private String recordingTime;
    private String recordingTimeSource;
    private String recordingTimeRawText;
    private String recordingTimeOriginal;
    /** 识别时使用的屏幕型号配置快照。 */
    private Long screenProfileId;
    private String screenProfileKey;
    private String screenProfileName;
    private Integer screenProfileVersion;
    private Boolean screenProfileFallback;
    private String screenProfileText;
    private String screenProfileSourceText;
    /** 1 是 / 0 否。 */
    private Integer cleanOk;
    private Integer levelOk;
    /** 是 / 否 / NA。 */
    private String internalCalibOk;
    /** 草稿 / 待复核 / 已打回 / 已复核 / 已作废。 */
    private String status;
    private String remark;
    private String checkerName;
    private String reviewerName;

    private JudgeResult judge;
    private CurveData curve;
    /** 识别值改动留痕（原值 → 确认值），用于详情页留痕区。 */
    private List<String> traces = new ArrayList<String>();
    /** 管理员启用的记录模板补充字段。 */
    private List<TemplateFieldView> templateFields = new ArrayList<TemplateFieldView>();

    public String getCleanText() {
        return yesNo(cleanOk);
    }

    public String getLevelText() {
        return yesNo(levelOk);
    }

    private String yesNo(Integer v) {
        if (v == null) {
            return "-";
        }
        return v == 1 ? "是" : "否";
    }

    public Long getRecordId() {
        return recordId;
    }

    public void setRecordId(Long recordId) {
        this.recordId = recordId;
    }

    public String getRecordNo() {
        return recordNo;
    }

    public void setRecordNo(String recordNo) {
        this.recordNo = recordNo;
    }

    public String getVideoNo() {
        return videoNo;
    }

    public void setVideoNo(String videoNo) {
        this.videoNo = videoNo;
    }

    public String getPerson() {
        return person;
    }

    public void setPerson(String person) {
        this.person = person;
    }

    public String getBalanceCode() {
        return balanceCode;
    }

    public void setBalanceCode(String balanceCode) {
        this.balanceCode = balanceCode;
    }

    public String getDept() {
        return dept;
    }

    public void setDept(String dept) {
        this.dept = dept;
    }

    public String getUniqueNo() {
        return uniqueNo;
    }

    public void setUniqueNo(String uniqueNo) {
        this.uniqueNo = uniqueNo;
    }

    public String getWeightBoxNo() {
        return weightBoxNo;
    }

    public void setWeightBoxNo(String weightBoxNo) {
        this.weightBoxNo = weightBoxNo;
    }

    public String getRangeText() {
        return rangeText;
    }

    public void setRangeText(String rangeText) {
        this.rangeText = rangeText;
    }

    public String getPrecisionText() {
        return precisionText;
    }

    public void setPrecisionText(String precisionText) {
        this.precisionText = precisionText;
    }

    public String getCheckDate() {
        return checkDate;
    }

    public void setCheckDate(String checkDate) {
        this.checkDate = checkDate;
    }

    public String getRecordingTime() {
        return recordingTime;
    }

    public void setRecordingTime(String recordingTime) {
        this.recordingTime = recordingTime;
    }

    public String getRecordingTimeSource() {
        return recordingTimeSource;
    }

    public void setRecordingTimeSource(String recordingTimeSource) {
        this.recordingTimeSource = recordingTimeSource;
    }

    public String getRecordingTimeRawText() {
        return recordingTimeRawText;
    }

    public void setRecordingTimeRawText(String recordingTimeRawText) {
        this.recordingTimeRawText = recordingTimeRawText;
    }

    public String getRecordingTimeOriginal() {
        return recordingTimeOriginal;
    }

    public void setRecordingTimeOriginal(String recordingTimeOriginal) {
        this.recordingTimeOriginal = recordingTimeOriginal;
    }

    public Long getScreenProfileId() {
        return screenProfileId;
    }

    public void setScreenProfileId(Long screenProfileId) {
        this.screenProfileId = screenProfileId;
    }

    public String getScreenProfileKey() {
        return screenProfileKey;
    }

    public void setScreenProfileKey(String screenProfileKey) {
        this.screenProfileKey = screenProfileKey;
    }

    public String getScreenProfileName() {
        return screenProfileName;
    }

    public void setScreenProfileName(String screenProfileName) {
        this.screenProfileName = screenProfileName;
    }

    public Integer getScreenProfileVersion() {
        return screenProfileVersion;
    }

    public void setScreenProfileVersion(Integer screenProfileVersion) {
        this.screenProfileVersion = screenProfileVersion;
    }

    public Boolean getScreenProfileFallback() {
        return screenProfileFallback;
    }

    public void setScreenProfileFallback(Boolean screenProfileFallback) {
        this.screenProfileFallback = screenProfileFallback;
    }

    public String getScreenProfileText() {
        return screenProfileText;
    }

    public void setScreenProfileText(String screenProfileText) {
        this.screenProfileText = screenProfileText;
    }

    public String getScreenProfileSourceText() {
        return screenProfileSourceText;
    }

    public void setScreenProfileSourceText(String screenProfileSourceText) {
        this.screenProfileSourceText = screenProfileSourceText;
    }

    public Integer getCleanOk() {
        return cleanOk;
    }

    public void setCleanOk(Integer cleanOk) {
        this.cleanOk = cleanOk;
    }

    public Integer getLevelOk() {
        return levelOk;
    }

    public void setLevelOk(Integer levelOk) {
        this.levelOk = levelOk;
    }

    public String getInternalCalibOk() {
        return internalCalibOk;
    }

    public void setInternalCalibOk(String internalCalibOk) {
        this.internalCalibOk = internalCalibOk;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public String getCheckerName() {
        return checkerName;
    }

    public void setCheckerName(String checkerName) {
        this.checkerName = checkerName;
    }

    public String getReviewerName() {
        return reviewerName;
    }

    public void setReviewerName(String reviewerName) {
        this.reviewerName = reviewerName;
    }

    public JudgeResult getJudge() {
        return judge;
    }

    public void setJudge(JudgeResult judge) {
        this.judge = judge;
    }

    public CurveData getCurve() {
        return curve;
    }

    public void setCurve(CurveData curve) {
        this.curve = curve;
    }

    public List<String> getTraces() {
        return traces;
    }

    public void setTraces(List<String> traces) {
        this.traces = traces;
    }

    public List<TemplateFieldView> getTemplateFields() {
        return templateFields;
    }

    public void setTemplateFields(List<TemplateFieldView> templateFields) {
        this.templateFields = templateFields;
    }
}
