package com.healthboot.pojo;

import java.io.Serializable;
import java.util.Date;

/**
 * 预约库存 Redis/MySQL 对账审计日志（t_stock_reconcile_log）。
 */
public class StockReconcileLog implements Serializable {
    private static final long serialVersionUID = 1L;

    public static final String DRIFT_NONE = "NONE";
    public static final String DRIFT_REDIS_MISSING = "REDIS_MISSING";
    public static final String DRIFT_REDIS_DRIFT = "REDIS_DRIFT";
    public static final String DRIFT_DB_RESERVATION_DRIFT = "DB_RESERVATION_DRIFT";

    private Long id;
    private Date orderDate;
    private Integer capacityNumber;
    private Integer dbReservations;
    private Integer activeOrderCount;
    private Integer redisBefore;
    private Integer redisAfter;
    private String driftType;
    private Integer repaired;
    private String detail;
    private Date createdTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Date getOrderDate() {
        return orderDate;
    }

    public void setOrderDate(Date orderDate) {
        this.orderDate = orderDate;
    }

    public Integer getCapacityNumber() {
        return capacityNumber;
    }

    public void setCapacityNumber(Integer capacityNumber) {
        this.capacityNumber = capacityNumber;
    }

    public Integer getDbReservations() {
        return dbReservations;
    }

    public void setDbReservations(Integer dbReservations) {
        this.dbReservations = dbReservations;
    }

    public Integer getActiveOrderCount() {
        return activeOrderCount;
    }

    public void setActiveOrderCount(Integer activeOrderCount) {
        this.activeOrderCount = activeOrderCount;
    }

    public Integer getRedisBefore() {
        return redisBefore;
    }

    public void setRedisBefore(Integer redisBefore) {
        this.redisBefore = redisBefore;
    }

    public Integer getRedisAfter() {
        return redisAfter;
    }

    public void setRedisAfter(Integer redisAfter) {
        this.redisAfter = redisAfter;
    }

    public String getDriftType() {
        return driftType;
    }

    public void setDriftType(String driftType) {
        this.driftType = driftType;
    }

    public Integer getRepaired() {
        return repaired;
    }

    public void setRepaired(Integer repaired) {
        this.repaired = repaired;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public Date getCreatedTime() {
        return createdTime;
    }

    public void setCreatedTime(Date createdTime) {
        this.createdTime = createdTime;
    }
}
