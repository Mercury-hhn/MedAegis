package com.healthboot.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 预约库存对账结果汇总 DTO（Dubbo 白名单包 com.healthboot.dto）。
 */
public class StockReconcileReportDto implements Serializable {
    private static final long serialVersionUID = 1L;

    private int scannedDates;
    private int driftCount;
    private int repairedCount;
    private int dbDriftCount;
    private int redisDriftCount;
    private int redisMissingCount;
    private List<Map<String, Object>> items = new ArrayList<>();

    public int getScannedDates() {
        return scannedDates;
    }

    public void setScannedDates(int scannedDates) {
        this.scannedDates = scannedDates;
    }

    public int getDriftCount() {
        return driftCount;
    }

    public void setDriftCount(int driftCount) {
        this.driftCount = driftCount;
    }

    public int getRepairedCount() {
        return repairedCount;
    }

    public void setRepairedCount(int repairedCount) {
        this.repairedCount = repairedCount;
    }

    public int getDbDriftCount() {
        return dbDriftCount;
    }

    public void setDbDriftCount(int dbDriftCount) {
        this.dbDriftCount = dbDriftCount;
    }

    public int getRedisDriftCount() {
        return redisDriftCount;
    }

    public void setRedisDriftCount(int redisDriftCount) {
        this.redisDriftCount = redisDriftCount;
    }

    public int getRedisMissingCount() {
        return redisMissingCount;
    }

    public void setRedisMissingCount(int redisMissingCount) {
        this.redisMissingCount = redisMissingCount;
    }

    public List<Map<String, Object>> getItems() {
        return items;
    }

    public void setItems(List<Map<String, Object>> items) {
        this.items = items == null ? new ArrayList<>() : items;
    }
}
