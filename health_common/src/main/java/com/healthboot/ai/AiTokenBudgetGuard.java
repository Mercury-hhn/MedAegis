package com.healthboot.ai;

import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 基于 Redis 原子计数的每日 AI Token 与成本预算治理守卫：
 * - ALLOW：日累计用量低于软阈值，正常路由主模型；
 * - SOFT_DEGRADE：达到软阈值（AI_DAILY_TOKEN_SOFT_LIMIT），优先路由低成本备模型并记录软预警；
 * - HARD_LIMIT_LOCAL_FALLBACK：达到硬上限（AI_DAILY_TOKEN_HARD_LIMIT），自动短路外部付费模型并安全降级至本地确定性规则引擎。
 */
public class AiTokenBudgetGuard {

    public enum BudgetDecision {
        ALLOW,
        SOFT_DEGRADE,
        HARD_LIMIT_LOCAL_FALLBACK
    }

    public static final long DEFAULT_SOFT_LIMIT_TOKENS = 500_000L;
    public static final long DEFAULT_HARD_LIMIT_TOKENS = 1_000_000L;
    public static final int BUDGET_KEY_TTL_SECONDS = 48 * 3600;
    // 默认按 DeepSeek 参考单价估算：输入 1.0 元/百万 tokens，输出 2.0 元/百万 tokens（1 元 = 1,000,000 micro-CNY）
    public static final double DEFAULT_INPUT_CNY_PER_1M = 1.0;
    public static final double DEFAULT_OUTPUT_CNY_PER_1M = 2.0;

    private final JedisPool jedisPool;
    private final long softLimitTokens;
    private final long hardLimitTokens;
    private final double inputCnyPer1M;
    private final double outputCnyPer1M;
    private final String keyPrefix;

    public AiTokenBudgetGuard(JedisPool jedisPool) {
        this(
                jedisPool,
                AiEnvConfig.getInt("AI_DAILY_TOKEN_SOFT_LIMIT", "ai.budget.soft-limit-tokens", (int) DEFAULT_SOFT_LIMIT_TOKENS),
                AiEnvConfig.getInt("AI_DAILY_TOKEN_HARD_LIMIT", "ai.budget.hard-limit-tokens", (int) DEFAULT_HARD_LIMIT_TOKENS),
                parseDoubleEnv("AI_INPUT_COST_PER_1M_CNY", DEFAULT_INPUT_CNY_PER_1M),
                parseDoubleEnv("AI_OUTPUT_COST_PER_1M_CNY", DEFAULT_OUTPUT_CNY_PER_1M),
                "AI:BUDGET"
        );
    }

    public AiTokenBudgetGuard(JedisPool jedisPool,
                              long softLimitTokens,
                              long hardLimitTokens,
                              double inputCnyPer1M,
                              double outputCnyPer1M,
                              String keyPrefix) {
        this.jedisPool = jedisPool;
        this.softLimitTokens = softLimitTokens <= 0 ? DEFAULT_SOFT_LIMIT_TOKENS : softLimitTokens;
        this.hardLimitTokens = hardLimitTokens <= 0 ? Math.max(this.softLimitTokens * 2, DEFAULT_HARD_LIMIT_TOKENS) : hardLimitTokens;
        this.inputCnyPer1M = inputCnyPer1M < 0 ? DEFAULT_INPUT_CNY_PER_1M : inputCnyPer1M;
        this.outputCnyPer1M = outputCnyPer1M < 0 ? DEFAULT_OUTPUT_CNY_PER_1M : outputCnyPer1M;
        this.keyPrefix = (keyPrefix == null || keyPrefix.trim().isEmpty()) ? "AI:BUDGET" : keyPrefix.trim();
    }

    public BudgetDecision evaluateToday() {
        long used = getTodayUsedTokens();
        if (used >= hardLimitTokens) {
            return BudgetDecision.HARD_LIMIT_LOCAL_FALLBACK;
        }
        if (used >= softLimitTokens) {
            return BudgetDecision.SOFT_DEGRADE;
        }
        return BudgetDecision.ALLOW;
    }

    public long getTodayUsedTokens() {
        if (jedisPool == null) {
            return 0L;
        }
        String tokenKey = tokenKeyFor(todayStr());
        try (Jedis jedis = jedisPool.getResource()) {
            String raw = jedis.get(tokenKey);
            return raw == null ? 0L : Long.parseLong(raw.trim());
        } catch (Exception ignored) {
            return 0L;
        }
    }

    public long getTodayCostMicros() {
        if (jedisPool == null) {
            return 0L;
        }
        String costKey = costKeyFor(todayStr());
        try (Jedis jedis = jedisPool.getResource()) {
            String raw = jedis.get(costKey);
            return raw == null ? 0L : Long.parseLong(raw.trim());
        } catch (Exception ignored) {
            return 0L;
        }
    }

    /**
     * 记录本次 LLM 真实 Token 消耗与微元级估算成本。
     */
    public long recordUsage(int promptTokens, int completionTokens) {
        int pt = Math.max(0, promptTokens);
        int ct = Math.max(0, completionTokens);
        int total = pt + ct;
        if (total <= 0 || jedisPool == null) {
            return getTodayUsedTokens();
        }
        long costMicros = estimateCostMicros(pt, ct);
        String date = todayStr();
        String tokenKey = tokenKeyFor(date);
        String costKey = costKeyFor(date);
        try (Jedis jedis = jedisPool.getResource()) {
            long updatedTokens = jedis.incrBy(tokenKey, total);
            jedis.expire(tokenKey, BUDGET_KEY_TTL_SECONDS);
            if (costMicros > 0) {
                jedis.incrBy(costKey, costMicros);
                jedis.expire(costKey, BUDGET_KEY_TTL_SECONDS);
            }
            return updatedTokens;
        } catch (Exception ignored) {
            return 0L;
        }
    }

    public long estimateCostMicros(int promptTokens, int completionTokens) {
        double costCny = (Math.max(0, promptTokens) / 1_000_000.0) * inputCnyPer1M
                + (Math.max(0, completionTokens) / 1_000_000.0) * outputCnyPer1M;
        return Math.round(costCny * 1_000_000.0);
    }

    public Map<String, Object> getDailySnapshot() {
        long used = getTodayUsedTokens();
        long costMicros = getTodayCostMicros();
        BudgetDecision decision;
        if (used >= hardLimitTokens) {
            decision = BudgetDecision.HARD_LIMIT_LOCAL_FALLBACK;
        } else if (used >= softLimitTokens) {
            decision = BudgetDecision.SOFT_DEGRADE;
        } else {
            decision = BudgetDecision.ALLOW;
        }
        double usagePct = hardLimitTokens <= 0 ? 0.0 : Math.round((used * 10000.0) / hardLimitTokens) / 100.0;
        double costCny = Math.round((costMicros / 1_000_000.0) * 10000.0) / 10000.0;

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("date", todayStr());
        map.put("usedTokens", used);
        map.put("softLimitTokens", softLimitTokens);
        map.put("hardLimitTokens", hardLimitTokens);
        map.put("usagePercent", usagePct);
        map.put("estimatedCostCny", costCny);
        map.put("status", decision.name());
        return map;
    }

    public long getSoftLimitTokens() {
        return softLimitTokens;
    }

    public long getHardLimitTokens() {
        return hardLimitTokens;
    }

    String tokenKeyFor(String dateStr) {
        return keyPrefix + ":TOKENS:" + dateStr;
    }

    String costKeyFor(String dateStr) {
        return keyPrefix + ":COST_MICROS:" + dateStr;
    }

    private String todayStr() {
        return new SimpleDateFormat("yyyy-MM-dd").format(new Date());
    }

    private static double parseDoubleEnv(String envKey, double defaultVal) {
        String raw = AiEnvConfig.get(envKey, null, null);
        if (raw == null) {
            return defaultVal;
        }
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException ignored) {
            return defaultVal;
        }
    }
}
