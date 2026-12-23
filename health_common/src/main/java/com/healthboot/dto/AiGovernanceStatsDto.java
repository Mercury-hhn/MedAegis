package com.healthboot.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 治理可观测统计看板 DTO（近 7/30 天）
 */
public class AiGovernanceStatsDto implements Serializable {
    private static final long serialVersionUID = 1L;

    private int days;
    private long totalCalls;
    private long successCalls;
    private long failedCalls;
    private long blockedCalls;
    private double successRate;
    private long inputBlockedCount;
    private long inputMaskedCount;
    private long outputBlockedCount;
    private long passCount;
    private double guardrailInterceptRate;
    private long fallbackCount;
    private double fallbackRate;
    private long schemaValidCount;
    private double schemaValidRate;
    private int p50LatencyMs;
    private int p95LatencyMs;
    private int avgLatencyMs;
    private long totalPromptTokens;
    private long totalCompletionTokens;
    private long totalTokens;
    private double avgCitationCount;
    private Map<String, Long> guardrailDistribution = new LinkedHashMap<>();
    private Map<String, Long> providerDistribution = new LinkedHashMap<>();
    private List<Map<String, Object>> dailyTrend = new ArrayList<>();
    private Map<String, Object> dailyBudget = new LinkedHashMap<>();
    private List<Map<String, Object>> circuitBreakers = new ArrayList<>();

    public int getDays() {
        return days;
    }

    public void setDays(int days) {
        this.days = days;
    }

    public long getTotalCalls() {
        return totalCalls;
    }

    public void setTotalCalls(long totalCalls) {
        this.totalCalls = totalCalls;
    }

    public long getSuccessCalls() {
        return successCalls;
    }

    public void setSuccessCalls(long successCalls) {
        this.successCalls = successCalls;
    }

    public long getFailedCalls() {
        return failedCalls;
    }

    public void setFailedCalls(long failedCalls) {
        this.failedCalls = failedCalls;
    }

    public long getBlockedCalls() {
        return blockedCalls;
    }

    public void setBlockedCalls(long blockedCalls) {
        this.blockedCalls = blockedCalls;
    }

    public double getSuccessRate() {
        return successRate;
    }

    public void setSuccessRate(double successRate) {
        this.successRate = successRate;
    }

    public long getInputBlockedCount() {
        return inputBlockedCount;
    }

    public void setInputBlockedCount(long inputBlockedCount) {
        this.inputBlockedCount = inputBlockedCount;
    }

    public long getInputMaskedCount() {
        return inputMaskedCount;
    }

    public void setInputMaskedCount(long inputMaskedCount) {
        this.inputMaskedCount = inputMaskedCount;
    }

    public long getOutputBlockedCount() {
        return outputBlockedCount;
    }

    public void setOutputBlockedCount(long outputBlockedCount) {
        this.outputBlockedCount = outputBlockedCount;
    }

    public long getPassCount() {
        return passCount;
    }

    public void setPassCount(long passCount) {
        this.passCount = passCount;
    }

    public double getGuardrailInterceptRate() {
        return guardrailInterceptRate;
    }

    public void setGuardrailInterceptRate(double guardrailInterceptRate) {
        this.guardrailInterceptRate = guardrailInterceptRate;
    }

    public long getFallbackCount() {
        return fallbackCount;
    }

    public void setFallbackCount(long fallbackCount) {
        this.fallbackCount = fallbackCount;
    }

    public double getFallbackRate() {
        return fallbackRate;
    }

    public void setFallbackRate(double fallbackRate) {
        this.fallbackRate = fallbackRate;
    }

    public long getSchemaValidCount() {
        return schemaValidCount;
    }

    public void setSchemaValidCount(long schemaValidCount) {
        this.schemaValidCount = schemaValidCount;
    }

    public double getSchemaValidRate() {
        return schemaValidRate;
    }

    public void setSchemaValidRate(double schemaValidRate) {
        this.schemaValidRate = schemaValidRate;
    }

    public int getP50LatencyMs() {
        return p50LatencyMs;
    }

    public void setP50LatencyMs(int p50LatencyMs) {
        this.p50LatencyMs = p50LatencyMs;
    }

    public int getP95LatencyMs() {
        return p95LatencyMs;
    }

    public void setP95LatencyMs(int p95LatencyMs) {
        this.p95LatencyMs = p95LatencyMs;
    }

    public int getAvgLatencyMs() {
        return avgLatencyMs;
    }

    public void setAvgLatencyMs(int avgLatencyMs) {
        this.avgLatencyMs = avgLatencyMs;
    }

    public long getTotalPromptTokens() {
        return totalPromptTokens;
    }

    public void setTotalPromptTokens(long totalPromptTokens) {
        this.totalPromptTokens = totalPromptTokens;
    }

    public long getTotalCompletionTokens() {
        return totalCompletionTokens;
    }

    public void setTotalCompletionTokens(long totalCompletionTokens) {
        this.totalCompletionTokens = totalCompletionTokens;
    }

    public long getTotalTokens() {
        return totalTokens;
    }

    public void setTotalTokens(long totalTokens) {
        this.totalTokens = totalTokens;
    }

    public double getAvgCitationCount() {
        return avgCitationCount;
    }

    public void setAvgCitationCount(double avgCitationCount) {
        this.avgCitationCount = avgCitationCount;
    }

    public Map<String, Long> getGuardrailDistribution() {
        return guardrailDistribution;
    }

    public void setGuardrailDistribution(Map<String, Long> guardrailDistribution) {
        this.guardrailDistribution = guardrailDistribution == null ? new LinkedHashMap<>() : guardrailDistribution;
    }

    public Map<String, Long> getProviderDistribution() {
        return providerDistribution;
    }

    public void setProviderDistribution(Map<String, Long> providerDistribution) {
        this.providerDistribution = providerDistribution == null ? new LinkedHashMap<>() : providerDistribution;
    }

    public List<Map<String, Object>> getDailyTrend() {
        return dailyTrend;
    }

    public void setDailyTrend(List<Map<String, Object>> dailyTrend) {
        this.dailyTrend = dailyTrend == null ? new ArrayList<>() : dailyTrend;
    }

    public Map<String, Object> getDailyBudget() {
        return dailyBudget;
    }

    public void setDailyBudget(Map<String, Object> dailyBudget) {
        this.dailyBudget = dailyBudget == null ? new LinkedHashMap<>() : dailyBudget;
    }

    public List<Map<String, Object>> getCircuitBreakers() {
        return circuitBreakers;
    }

    public void setCircuitBreakers(List<Map<String, Object>> circuitBreakers) {
        this.circuitBreakers = circuitBreakers == null ? new ArrayList<>() : circuitBreakers;
    }
}
