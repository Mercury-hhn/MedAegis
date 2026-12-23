package com.healthboot.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * HEALTH_CHAT 结构化输出 DTO（含医疗非诊疗免责声明、趋势摘要、知识库溯源与治理元数据）
 */
public class AiHealthChatResponse implements Serializable {
    private static final long serialVersionUID = 1L;

    private String riskLevel;
    private String summary;
    private List<String> abnormalHighlights = new ArrayList<>();
    private List<IndicatorTrendItemDto> trendSummary = new ArrayList<>();
    private List<String> actionItems = new ArrayList<>();
    private String followUpAdvice;
    private List<AiCitationDto> citations = new ArrayList<>();
    private List<AiToolCardDto> toolCards = new ArrayList<>();
    private String disclaimer;

    // Governance & Runtime Observability Metadata
    private String sessionId;
    private String guardrailAction;
    private boolean schemaValid;
    private String providerName;
    private String modelName;
    private boolean fallbackUsed;
    private Integer promptVersion;
    private Integer latencyMs;
    private Integer ttftMs;
    private Integer promptTokens;
    private Integer completionTokens;
    private boolean cached;
    private boolean rateLimited;
    private String traceId;
    private String renderedText;

    public String getRiskLevel() {
        return riskLevel;
    }

    public void setRiskLevel(String riskLevel) {
        this.riskLevel = riskLevel;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public List<String> getAbnormalHighlights() {
        return abnormalHighlights;
    }

    public void setAbnormalHighlights(List<String> abnormalHighlights) {
        this.abnormalHighlights = abnormalHighlights == null ? new ArrayList<>() : abnormalHighlights;
    }

    public List<IndicatorTrendItemDto> getTrendSummary() {
        return trendSummary;
    }

    public void setTrendSummary(List<IndicatorTrendItemDto> trendSummary) {
        this.trendSummary = trendSummary == null ? new ArrayList<>() : trendSummary;
    }

    public List<String> getActionItems() {
        return actionItems;
    }

    public void setActionItems(List<String> actionItems) {
        this.actionItems = actionItems == null ? new ArrayList<>() : actionItems;
    }

    public String getFollowUpAdvice() {
        return followUpAdvice;
    }

    public void setFollowUpAdvice(String followUpAdvice) {
        this.followUpAdvice = followUpAdvice;
    }

    public List<AiCitationDto> getCitations() {
        return citations;
    }

    public void setCitations(List<AiCitationDto> citations) {
        this.citations = citations == null ? new ArrayList<>() : citations;
    }

    public List<AiToolCardDto> getToolCards() {
        return toolCards;
    }

    public void setToolCards(List<AiToolCardDto> toolCards) {
        this.toolCards = toolCards == null ? new ArrayList<>() : toolCards;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getDisclaimer() {
        return disclaimer;
    }

    public void setDisclaimer(String disclaimer) {
        this.disclaimer = disclaimer;
    }

    public String getGuardrailAction() {
        return guardrailAction;
    }

    public void setGuardrailAction(String guardrailAction) {
        this.guardrailAction = guardrailAction;
    }

    public boolean isSchemaValid() {
        return schemaValid;
    }

    public void setSchemaValid(boolean schemaValid) {
        this.schemaValid = schemaValid;
    }

    public String getProviderName() {
        return providerName;
    }

    public void setProviderName(String providerName) {
        this.providerName = providerName;
    }

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        this.modelName = modelName;
    }

    public boolean isFallbackUsed() {
        return fallbackUsed;
    }

    public void setFallbackUsed(boolean fallbackUsed) {
        this.fallbackUsed = fallbackUsed;
    }

    public Integer getPromptVersion() {
        return promptVersion;
    }

    public void setPromptVersion(Integer promptVersion) {
        this.promptVersion = promptVersion;
    }

    public Integer getLatencyMs() {
        return latencyMs;
    }

    public void setLatencyMs(Integer latencyMs) {
        this.latencyMs = latencyMs;
    }

    public Integer getTtftMs() {
        return ttftMs;
    }

    public void setTtftMs(Integer ttftMs) {
        this.ttftMs = ttftMs;
    }

    public Integer getPromptTokens() {
        return promptTokens;
    }

    public void setPromptTokens(Integer promptTokens) {
        this.promptTokens = promptTokens;
    }

    public Integer getCompletionTokens() {
        return completionTokens;
    }

    public void setCompletionTokens(Integer completionTokens) {
        this.completionTokens = completionTokens;
    }

    public boolean isCached() {
        return cached;
    }

    public void setCached(boolean cached) {
        this.cached = cached;
    }

    public boolean isRateLimited() {
        return rateLimited;
    }

    public void setRateLimited(boolean rateLimited) {
        this.rateLimited = rateLimited;
    }

    public String getTraceId() {
        return traceId;
    }

    public void setTraceId(String traceId) {
        this.traceId = traceId;
    }

    public String getRenderedText() {
        return renderedText;
    }

    public void setRenderedText(String renderedText) {
        this.renderedText = renderedText;
    }
}
