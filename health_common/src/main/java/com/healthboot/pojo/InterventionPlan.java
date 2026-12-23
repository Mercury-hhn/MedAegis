package com.healthboot.pojo;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.io.Serializable;
import java.util.Date;

/**
 * 干预方案持久化实体
 */
public class InterventionPlan implements Serializable {
    private Integer memberId;
    private String foodPlan;
    private String sportPlan;
    private String comment;
    private String updatedBy;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updatedTime;

    /**
     * 状态：ACTIVE/CLOSED
     */
    private String status;

    /**
     * 是否达标：0/1
     */
    private Integer goalAchieved;

    /**
     * 达标说明
     */
    private String achievedNote;

    /**
     * 关闭原因
     */
    private String closeReason;

    /**
     * 关闭人
     */
    private String closeBy;

    /**
     * 关闭时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date closeTime;

    public Integer getMemberId() {
        return memberId;
    }

    public void setMemberId(Integer memberId) {
        this.memberId = memberId;
    }

    public String getFoodPlan() {
        return foodPlan;
    }

    public void setFoodPlan(String foodPlan) {
        this.foodPlan = foodPlan;
    }

    public String getSportPlan() {
        return sportPlan;
    }

    public void setSportPlan(String sportPlan) {
        this.sportPlan = sportPlan;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    public void setUpdatedBy(String updatedBy) {
        this.updatedBy = updatedBy;
    }

    public Date getUpdatedTime() {
        return updatedTime;
    }

    public void setUpdatedTime(Date updatedTime) {
        this.updatedTime = updatedTime;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getGoalAchieved() {
        return goalAchieved;
    }

    public void setGoalAchieved(Integer goalAchieved) {
        this.goalAchieved = goalAchieved;
    }

    public String getAchievedNote() {
        return achievedNote;
    }

    public void setAchievedNote(String achievedNote) {
        this.achievedNote = achievedNote;
    }

    public String getCloseReason() {
        return closeReason;
    }

    public void setCloseReason(String closeReason) {
        this.closeReason = closeReason;
    }

    public String getCloseBy() {
        return closeBy;
    }

    public void setCloseBy(String closeBy) {
        this.closeBy = closeBy;
    }

    public Date getCloseTime() {
        return closeTime;
    }

    public void setCloseTime(Date closeTime) {
        this.closeTime = closeTime;
    }
}
