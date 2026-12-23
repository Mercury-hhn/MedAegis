package com.healthboot.dto;

import com.healthboot.pojo.HealthKbChunk;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * SSE 流式接口轻量预准备上下文（通过 Dubbo 快速获取模板、趋势、RAG 召回切片及输入护栏预检结论，避免长耗时推理阻塞 Dubbo 线程）
 */
public class AiChatContextDto implements Serializable {
    private static final long serialVersionUID = 1L;

    private boolean blocked;
    private boolean masked;
    private boolean rateLimited;
    private boolean cacheHit;
    private String blockReason;
    private String guardrailAction;
    private String scene;
    private String templateCode;
    private String traceId;
    private String sessionId;
    private Integer promptVersion;
    private String sanitizedQuestion;
    private String systemPrompt;
    private String userPrompt;
    private boolean generalQaCacheable;
    private String cacheKey;
    private String reportRiskLevel;
    private List<IndicatorTrendItemDto> trends = new ArrayList<>();
    private List<HealthKbChunk> retrievedChunks = new ArrayList<>();
    private List<AiToolCardDto> toolCards = new ArrayList<>();
    private AiHealthChatResponse shortCircuitResponse;

    public boolean isBlocked() {
        return blocked;
    }

    public void setBlocked(boolean blocked) {
        this.blocked = blocked;
    }

    public boolean isMasked() {
        return masked;
    }

    public void setMasked(boolean masked) {
        this.masked = masked;
    }

    public boolean isRateLimited() {
        return rateLimited;
    }

    public void setRateLimited(boolean rateLimited) {
        this.rateLimited = rateLimited;
    }

    public boolean isCacheHit() {
        return cacheHit;
    }

    public void setCacheHit(boolean cacheHit) {
        this.cacheHit = cacheHit;
    }

    public String getBlockReason() {
        return blockReason;
    }

    public void setBlockReason(String blockReason) {
        this.blockReason = blockReason;
    }

    public String getGuardrailAction() {
        return guardrailAction;
    }

    public void setGuardrailAction(String guardrailAction) {
        this.guardrailAction = guardrailAction;
    }

    public String getScene() {
        return scene;
    }

    public void setScene(String scene) {
        this.scene = scene;
    }

    public String getTemplateCode() {
        return templateCode;
    }

    public void setTemplateCode(String templateCode) {
        this.templateCode = templateCode;
    }

    public String getTraceId() {
        return traceId;
    }

    public void setTraceId(String traceId) {
        this.traceId = traceId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public Integer getPromptVersion() {
        return promptVersion;
    }

    public void setPromptVersion(Integer promptVersion) {
        this.promptVersion = promptVersion;
    }

    public String getSanitizedQuestion() {
        return sanitizedQuestion;
    }

    public void setSanitizedQuestion(String sanitizedQuestion) {
        this.sanitizedQuestion = sanitizedQuestion;
    }

    public String getSystemPrompt() {
        return systemPrompt;
    }

    public void setSystemPrompt(String systemPrompt) {
        this.systemPrompt = systemPrompt;
    }

    public String getUserPrompt() {
        return userPrompt;
    }

    public void setUserPrompt(String userPrompt) {
        this.userPrompt = userPrompt;
    }

    public boolean isGeneralQaCacheable() {
        return generalQaCacheable;
    }

    public void setGeneralQaCacheable(boolean generalQaCacheable) {
        this.generalQaCacheable = generalQaCacheable;
    }

    public String getCacheKey() {
        return cacheKey;
    }

    public void setCacheKey(String cacheKey) {
        this.cacheKey = cacheKey;
    }

    public String getReportRiskLevel() {
        return reportRiskLevel;
    }

    public void setReportRiskLevel(String reportRiskLevel) {
        this.reportRiskLevel = reportRiskLevel;
    }

    public List<IndicatorTrendItemDto> getTrends() {
        return trends;
    }

    public void setTrends(List<IndicatorTrendItemDto> trends) {
        this.trends = trends == null ? new ArrayList<>() : trends;
    }

    public List<HealthKbChunk> getRetrievedChunks() {
        return retrievedChunks;
    }

    public void setRetrievedChunks(List<HealthKbChunk> retrievedChunks) {
        this.retrievedChunks = retrievedChunks == null ? new ArrayList<>() : retrievedChunks;
    }

    public List<AiToolCardDto> getToolCards() {
        return toolCards;
    }

    public void setToolCards(List<AiToolCardDto> toolCards) {
        this.toolCards = toolCards == null ? new ArrayList<>() : toolCards;
    }

    public AiHealthChatResponse getShortCircuitResponse() {
        return shortCircuitResponse;
    }

    public void setShortCircuitResponse(AiHealthChatResponse shortCircuitResponse) {
        this.shortCircuitResponse = shortCircuitResponse;
    }
}
