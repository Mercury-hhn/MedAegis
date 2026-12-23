package com.healthboot.pojo;

import java.io.Serializable;
import java.util.Date;

public class AiCallLog implements Serializable {
    private Integer id;
    private String traceId;
    private String scene;
    private String templateCode;
    private String model;
    private String status;
    private Integer blocked;
    private Integer masked;
    private Integer durationMs;
    private Integer requestChars;
    private Integer responseChars;
    private String requestText;
    private String responseText;
    private String errorMessage;
    private Integer promptVersion;
    private String providerName;
    private String modelName;
    private Integer promptTokens;
    private Integer completionTokens;
    private Integer latencyMs;
    private String guardrailAction;
    private Integer schemaValid;
    private Integer fallbackUsed;
    private Integer citationCount;
    private Date createdTime;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getTraceId() {
        return traceId;
    }

    public void setTraceId(String traceId) {
        this.traceId = traceId;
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

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getBlocked() {
        return blocked;
    }

    public void setBlocked(Integer blocked) {
        this.blocked = blocked;
    }

    public Integer getMasked() {
        return masked;
    }

    public void setMasked(Integer masked) {
        this.masked = masked;
    }

    public Integer getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(Integer durationMs) {
        this.durationMs = durationMs;
    }

    public Integer getRequestChars() {
        return requestChars;
    }

    public void setRequestChars(Integer requestChars) {
        this.requestChars = requestChars;
    }

    public Integer getResponseChars() {
        return responseChars;
    }

    public void setResponseChars(Integer responseChars) {
        this.responseChars = responseChars;
    }

    public String getRequestText() {
        return requestText;
    }

    public void setRequestText(String requestText) {
        this.requestText = requestText;
    }

    public String getResponseText() {
        return responseText;
    }

    public void setResponseText(String responseText) {
        this.responseText = responseText;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public Date getCreatedTime() {
        return createdTime;
    }

    public void setCreatedTime(Date createdTime) {
        this.createdTime = createdTime;
    }

    public Integer getPromptVersion() {
        return promptVersion;
    }

    public void setPromptVersion(Integer promptVersion) {
        this.promptVersion = promptVersion;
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

    public Integer getLatencyMs() {
        return latencyMs;
    }

    public void setLatencyMs(Integer latencyMs) {
        this.latencyMs = latencyMs;
    }

    public String getGuardrailAction() {
        return guardrailAction;
    }

    public void setGuardrailAction(String guardrailAction) {
        this.guardrailAction = guardrailAction;
    }

    public Integer getSchemaValid() {
        return schemaValid;
    }

    public void setSchemaValid(Integer schemaValid) {
        this.schemaValid = schemaValid;
    }

    public Integer getFallbackUsed() {
        return fallbackUsed;
    }

    public void setFallbackUsed(Integer fallbackUsed) {
        this.fallbackUsed = fallbackUsed;
    }

    public Integer getCitationCount() {
        return citationCount;
    }

    public void setCitationCount(Integer citationCount) {
        this.citationCount = citationCount;
    }
}
