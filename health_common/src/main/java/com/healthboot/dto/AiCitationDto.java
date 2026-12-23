package com.healthboot.dto;

import java.io.Serializable;

/**
 * 知识库检索与防幻觉引用溯源 DTO
 */
public class AiCitationDto implements Serializable {
    private static final long serialVersionUID = 1L;

    private Integer chunkId;
    private String docCode;
    private String title;
    private String sourceName;

    public AiCitationDto() {
    }

    public AiCitationDto(Integer chunkId, String docCode, String title, String sourceName) {
        this.chunkId = chunkId;
        this.docCode = docCode;
        this.title = title;
        this.sourceName = sourceName;
    }

    public Integer getChunkId() {
        return chunkId;
    }

    public void setChunkId(Integer chunkId) {
        this.chunkId = chunkId;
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

    public String getSourceName() {
        return sourceName;
    }

    public void setSourceName(String sourceName) {
        this.sourceName = sourceName;
    }
}
