package com.healthboot.pojo;

import java.io.Serializable;
import java.util.Date;

/**
 * 体检指标医学科普与复查指引知识切片（RAG 知识库）
 */
public class HealthKbChunk implements Serializable {
    private static final long serialVersionUID = 1L;

    private Integer id;
    private String docCode;
    private String title;
    private String category;
    private String indicatorTags;
    private String content;
    private String sourceName;
    private Integer enabled;
    private Date updatedTime;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getDocCode() {
        return docCode;
    }

    public void setDocCode(String docCode) {
        this.docCode = docCode;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getIndicatorTags() {
        return indicatorTags;
    }

    public void setIndicatorTags(String indicatorTags) {
        this.indicatorTags = indicatorTags;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getSourceName() {
        return sourceName;
    }

    public void setSourceName(String sourceName) {
        this.sourceName = sourceName;
    }

    public Integer getEnabled() {
        return enabled;
    }

    public void setEnabled(Integer enabled) {
        this.enabled = enabled;
    }

    public Date getUpdatedTime() {
        return updatedTime;
    }

    public void setUpdatedTime(Date updatedTime) {
        this.updatedTime = updatedTime;
    }
}
