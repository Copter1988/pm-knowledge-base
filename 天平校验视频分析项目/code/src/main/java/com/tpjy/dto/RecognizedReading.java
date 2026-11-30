package com.tpjy.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** 一次示值的识别/录入结果（seq 1~9）。 */
public class RecognizedReading {

    private int seq;
    /** 归属砝码分组：L1 / L2 / L3。 */
    private String level;
    /** 该组砝码标称值（g），未提供则为 null。 */
    private BigDecimal nominal;
    /** 示值数值；未识别到为 null。 */
    private BigDecimal value;
    /** 原始文本（人工补录时保留用户输入，便于追溯）。 */
    private String rawValue;
    /** 天平实际显示单位：g / mg。 */
    private String displayUnit = "g";
    /** 测量时间（yyyy-MM-dd HH:mm），与视频时间点 clock 分开保存。 */
    private String measureTime;
    /** 该示值对应的视频时间点，形如 10:15。 */
    private String clock;
    private Integer second;
    /** 是否被人工改动过（来自 read_trace）。 */
    private boolean changed;
    /** 是否由本地数字 OCR 自动预填。 */
    private boolean autoRecognized;
    private double ocrConfidence;
    /** 本行 OCR 使用的路径：PROFILE / GENERIC_FALLBACK / GENERIC。 */
    private String ocrSource;
    /** 识别值与标称值相差过大，通常是串组或 OCR 错位。 */
    private boolean nominalMismatch;
    private String nominalWarning;

    public int getSeq() {
        return seq;
    }

    public void setSeq(int seq) {
        this.seq = seq;
    }

    public String getLevel() {
        return level;
    }

    public void setLevel(String level) {
        this.level = level;
    }

    public BigDecimal getNominal() {
        return nominal;
    }

    public void setNominal(BigDecimal nominal) {
        this.nominal = nominal;
    }

    public BigDecimal getValue() {
        return value;
    }

    public void setValue(BigDecimal value) {
        this.value = value;
    }

    public String getRawValue() {
        return rawValue;
    }

    public void setRawValue(String rawValue) {
        this.rawValue = rawValue;
    }

    public String getDisplayUnit() {
        return displayUnit;
    }

    public void setDisplayUnit(String displayUnit) {
        this.displayUnit = displayUnit == null || displayUnit.trim().isEmpty() ? "g" : displayUnit;
    }

    public String getMeasureTime() {
        return measureTime;
    }

    public void setMeasureTime(String measureTime) {
        this.measureTime = measureTime;
    }

    public String getClock() {
        return clock;
    }

    public void setClock(String clock) {
        this.clock = clock;
    }

    public Integer getSecond() {
        return second;
    }

    public void setSecond(Integer second) {
        this.second = second;
    }

    public boolean isChanged() {
        return changed;
    }

    public void setChanged(boolean changed) {
        this.changed = changed;
    }

    public boolean isAutoRecognized() {
        return autoRecognized;
    }

    public void setAutoRecognized(boolean autoRecognized) {
        this.autoRecognized = autoRecognized;
    }

    public double getOcrConfidence() {
        return ocrConfidence;
    }

    public void setOcrConfidence(double ocrConfidence) {
        this.ocrConfidence = ocrConfidence;
    }

    public String getOcrSource() {
        return ocrSource;
    }

    public void setOcrSource(String ocrSource) {
        this.ocrSource = ocrSource;
    }

    public boolean isNominalMismatch() {
        return nominalMismatch;
    }

    public void setNominalMismatch(boolean nominalMismatch) {
        this.nominalMismatch = nominalMismatch;
    }

    public String getNominalWarning() {
        return nominalWarning;
    }

    public void setNominalWarning(String nominalWarning) {
        this.nominalWarning = nominalWarning;
    }

    /** 以 1% 为明显串组阈值；普通校准超差仍由 JudgeService 的 0.05% 判定。 */
    public void evaluateNominalMismatch() {
        nominalMismatch = false;
        nominalWarning = null;
        if (value == null || nominal == null || nominal.signum() == 0) {
            return;
        }
        BigDecimal relative = value.subtract(nominal).abs()
                .divide(nominal.abs(), 8, RoundingMode.HALF_UP);
        if (relative.compareTo(new BigDecimal("0.01")) <= 0) {
            return;
        }
        nominalMismatch = true;
        String percent = relative.multiply(new BigDecimal("100"))
                .setScale(1, RoundingMode.HALF_UP).toPlainString();
        nominalWarning = "第 " + seq + " 次 " + level + "-"
                + ((seq - 1) % 3 + 1)
                + " 识别值 " + value.stripTrailingZeros().toPlainString()
                + " g 与标称值 " + nominal.stripTrailingZeros().toPlainString()
                + " g 相差 " + percent + "%，疑似串组或 OCR 识别错误，请核对";
    }
}
