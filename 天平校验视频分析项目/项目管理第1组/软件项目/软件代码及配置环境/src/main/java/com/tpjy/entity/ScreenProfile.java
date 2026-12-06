package com.tpjy.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.math.BigDecimal;
import java.util.Date;

/** 天平屏幕型号配置。同一 profileKey 可保留多个版本。 */
@TableName("screen_profile")
public class ScreenProfile {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String profileKey;
    private Integer versionNo;
    private String displayName;
    private String brand;
    private String model;
    private BigDecimal roiX;
    private BigDecimal roiY;
    private BigDecimal roiWidth;
    private BigDecimal roiHeight;
    private String preprocessMode;
    private Integer expectedDecimalDigits;
    private Integer allowMg;
    private String stableMode;
    private Integer stableSeconds;
    private Integer active;
    private Date effectiveFrom;
    private Date effectiveTo;
    private String remark;
    private Date createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getProfileKey() {
        return profileKey;
    }

    public void setProfileKey(String profileKey) {
        this.profileKey = profileKey;
    }

    public Integer getVersionNo() {
        return versionNo;
    }

    public void setVersionNo(Integer versionNo) {
        this.versionNo = versionNo;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public BigDecimal getRoiX() {
        return roiX;
    }

    public void setRoiX(BigDecimal roiX) {
        this.roiX = roiX;
    }

    public BigDecimal getRoiY() {
        return roiY;
    }

    public void setRoiY(BigDecimal roiY) {
        this.roiY = roiY;
    }

    public BigDecimal getRoiWidth() {
        return roiWidth;
    }

    public void setRoiWidth(BigDecimal roiWidth) {
        this.roiWidth = roiWidth;
    }

    public BigDecimal getRoiHeight() {
        return roiHeight;
    }

    public void setRoiHeight(BigDecimal roiHeight) {
        this.roiHeight = roiHeight;
    }

    public String getPreprocessMode() {
        return preprocessMode;
    }

    public void setPreprocessMode(String preprocessMode) {
        this.preprocessMode = preprocessMode;
    }

    public Integer getExpectedDecimalDigits() {
        return expectedDecimalDigits;
    }

    public void setExpectedDecimalDigits(Integer expectedDecimalDigits) {
        this.expectedDecimalDigits = expectedDecimalDigits;
    }

    public Integer getAllowMg() {
        return allowMg;
    }

    public void setAllowMg(Integer allowMg) {
        this.allowMg = allowMg;
    }

    public String getStableMode() {
        return stableMode;
    }

    public void setStableMode(String stableMode) {
        this.stableMode = stableMode;
    }

    public Integer getStableSeconds() {
        return stableSeconds;
    }

    public void setStableSeconds(Integer stableSeconds) {
        this.stableSeconds = stableSeconds;
    }

    public Integer getActive() {
        return active;
    }

    public void setActive(Integer active) {
        this.active = active;
    }

    public Date getEffectiveFrom() {
        return effectiveFrom;
    }

    public void setEffectiveFrom(Date effectiveFrom) {
        this.effectiveFrom = effectiveFrom;
    }

    public Date getEffectiveTo() {
        return effectiveTo;
    }

    public void setEffectiveTo(Date effectiveTo) {
        this.effectiveTo = effectiveTo;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }
}
