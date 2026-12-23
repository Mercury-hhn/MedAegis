package com.healthboot.dto;

import java.io.Serializable;

/**
 * 代码侧确定性多期体检指标趋势对比条目
 */
public class IndicatorTrendItemDto implements Serializable {
    private static final long serialVersionUID = 1L;

    public static final String DIR_UP = "UP";
    public static final String DIR_DOWN = "DOWN";
    public static final String DIR_STABLE = "STABLE";
    public static final String DIR_FIRST_RECORD = "FIRST_RECORD";

    public static final String STATUS_PERSISTENT_ABNORMAL = "PERSISTENT_ABNORMAL";
    public static final String STATUS_RECOVERED = "RECOVERED";
    public static final String STATUS_NEW_ABNORMAL = "NEW_ABNORMAL";
    public static final String STATUS_NORMAL = "NORMAL";

    private String indicatorCode;
    private String indicatorName;
    private String unit;
    private String latestDate;
    private Double latestValue;
    private String previousDate;
    private Double previousValue;
    private Double delta;
    private String direction;
    private String status;
    private Integer abnormalCount;
    private Integer totalCount;
    private String refRange;
    private String summary;

    public String getIndicatorCode() {
        return indicatorCode;
    }

    public void setIndicatorCode(String indicatorCode) {
        this.indicatorCode = indicatorCode;
    }

    public String getIndicatorName() {
        return indicatorName;
    }

    public void setIndicatorName(String indicatorName) {
        this.indicatorName = indicatorName;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public String getLatestDate() {
        return latestDate;
    }

    public void setLatestDate(String latestDate) {
        this.latestDate = latestDate;
    }

    public Double getLatestValue() {
        return latestValue;
    }

    public void setLatestValue(Double latestValue) {
        this.latestValue = latestValue;
    }

    public String getPreviousDate() {
        return previousDate;
    }

    public void setPreviousDate(String previousDate) {
        this.previousDate = previousDate;
    }

    public Double getPreviousValue() {
        return previousValue;
    }

    public void setPreviousValue(Double previousValue) {
        this.previousValue = previousValue;
    }

    public Double getDelta() {
        return delta;
    }

    public void setDelta(Double delta) {
        this.delta = delta;
    }

    public String getDirection() {
        return direction;
    }

    public void setDirection(String direction) {
        this.direction = direction;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getAbnormalCount() {
        return abnormalCount;
    }

    public void setAbnormalCount(Integer abnormalCount) {
        this.abnormalCount = abnormalCount;
    }

    public Integer getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(Integer totalCount) {
        this.totalCount = totalCount;
    }

    public String getRefRange() {
        return refRange;
    }

    public void setRefRange(String refRange) {
        this.refRange = refRange;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }
}
