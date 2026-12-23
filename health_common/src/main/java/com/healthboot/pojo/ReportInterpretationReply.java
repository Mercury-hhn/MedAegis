package com.healthboot.pojo;

import java.io.Serializable;
import java.util.Date;

/**
 * 报告解读互动消息（会员反馈/管理师回复）
 */
public class ReportInterpretationReply implements Serializable {
    private Integer id;
    private Integer interpretationId;
    private String senderRole;
    private String senderName;
    private String content;
    private Date createdTime;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getInterpretationId() {
        return interpretationId;
    }

    public void setInterpretationId(Integer interpretationId) {
        this.interpretationId = interpretationId;
    }

    public String getSenderRole() {
        return senderRole;
    }

    public void setSenderRole(String senderRole) {
        this.senderRole = senderRole;
    }

    public String getSenderName() {
        return senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Date getCreatedTime() {
        return createdTime;
    }

    public void setCreatedTime(Date createdTime) {
        this.createdTime = createdTime;
    }
}

