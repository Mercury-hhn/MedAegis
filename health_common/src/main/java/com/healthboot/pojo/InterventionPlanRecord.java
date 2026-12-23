package com.healthboot.pojo;

import java.io.Serializable;
import java.util.Date;

public class InterventionPlanRecord implements Serializable {
    private Integer id;
    private Integer memberId;
    private Integer versionNo;
    private String foodPlan;
    private String sportPlan;
    private String comment;
    private String updatedBy;
    private Date updatedTime;
    private String changeReason;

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
    private Date closeTime;
    private String confirmStatus;
    private String feedbackText;
    private Date feedbackTime;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getMemberId() {
        return memberId;
    }

    public void setMemberId(Integer memberId) {
        this.memberId = memberId;
    }

    public Integer getVersionNo() {
        return versionNo;
    }

    public void setVersionNo(Integer versionNo) {
        this.versionNo = versionNo;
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

    public String getChangeReason() {
        return changeReason;
    }

    public void setChangeReason(String changeReason) {
        this.changeReason = changeReason;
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

    public String getConfirmStatus() {
        return confirmStatus;
    }

    public void setConfirmStatus(String confirmStatus) {
        this.confirmStatus = confirmStatus;
    }

    public String getFeedbackText() {
        return feedbackText;
    }

    public void setFeedbackText(String feedbackText) {
        this.feedbackText = feedbackText;
    }

    public Date getFeedbackTime() {
        return feedbackTime;
    }

    public void setFeedbackTime(Date feedbackTime) {
        this.feedbackTime = feedbackTime;
    }
}
