package com.healthboot.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * FOLLOWUP_SCRIPT 结构化输出 DTO（随访话术标准结构）
 */
public class AiFollowupScriptResponse implements Serializable {
    private static final long serialVersionUID = 1L;

    private String opening;
    private List<String> keyReminders = new ArrayList<>();
    private List<String> actionItems = new ArrayList<>();
    private String followUpAdvice;
    private String closing;
    private List<AiCitationDto> citations = new ArrayList<>();
    private String disclaimer;

    private String guardrailAction;
    private boolean schemaValid;
    private String providerName;
    private String modelName;
    private boolean fallbackUsed;
    private Integer promptVersion;
    private Integer latencyMs;
    private Integer promptTokens;
    private Integer completionTokens;
    private String traceId;
    private String renderedText;

    public String getOpening() {
        return opening;
    }

    public void setOpening(String opening) {
        this.opening = opening;
    }

    public List<String> getKeyReminders() {
        return keyReminders;
    }

    public void setKeyReminders(List<String> keyReminders) {
        this.keyReminders = keyReminders == null ? new ArrayList<>() : keyReminders;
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

    public String getClosing() {
        return closing;
    }

    public void setClosing(String closing) {
        this.closing = closing;
    }

    public List<AiCitationDto> getCitations() {
        return citations;
    }

    public void setCitations(List<AiCitationDto> citations) {
        this.citations = citations == null ? new ArrayList<>() : citations;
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
