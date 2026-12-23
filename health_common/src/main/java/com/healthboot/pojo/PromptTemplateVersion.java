package com.healthboot.pojo;

import java.io.Serializable;
import java.util.Date;

/**
 * AI 提示词模板版本历史记录（支持 DRAFT / ACTIVE / ARCHIVED 与一键回滚）
 */
public class PromptTemplateVersion implements Serializable {
    private static final long serialVersionUID = 1L;

    private Integer id;
    private String templateCode;
    private Integer version;
    private String name;
    private String scene;
    private String systemTpl;
    private String userTpl;
    private String status;
    private String changeNote;
    private String publishedBy;
    private Date publishedTime;
    private Date createdTime;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getTemplateCode() {
        return templateCode;
    }

    public void setTemplateCode(String templateCode) {
        this.templateCode = templateCode;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getScene() {
        return scene;
    }

    public void setScene(String scene) {
        this.scene = scene;
    }

    public String getSystemTpl() {
        return systemTpl;
    }

    public void setSystemTpl(String systemTpl) {
        this.systemTpl = systemTpl;
    }

    public String getUserTpl() {
        return userTpl;
    }

    public void setUserTpl(String userTpl) {
        this.userTpl = userTpl;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getChangeNote() {
        return changeNote;
    }

    public void setChangeNote(String changeNote) {
        this.changeNote = changeNote;
    }

    public String getPublishedBy() {
        return publishedBy;
    }

    public void setPublishedBy(String publishedBy) {
        this.publishedBy = publishedBy;
    }

    public Date getPublishedTime() {
        return publishedTime;
    }

    public void setPublishedTime(Date publishedTime) {
        this.publishedTime = publishedTime;
    }

    public Date getCreatedTime() {
        return createdTime;
    }

    public void setCreatedTime(Date createdTime) {
        this.createdTime = createdTime;
    }
}
