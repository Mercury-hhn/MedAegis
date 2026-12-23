package com.healthboot.ai;

import com.alibaba.fastjson.JSON;
import com.healthboot.dto.AiHealthChatResponse;
import org.apache.commons.codec.digest.DigestUtils;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

import java.util.Arrays;
import java.util.Collections;
import java.util.Locale;
import java.util.UUID;

/**
 * 基于 Redis + Lua 的 AI 滑动窗口限流器与通用科普问答短 TTL 缓存。
 * 当 Redis 不可用时平滑放行/跳过缓存，不阻塞核心业务链路。
 */
public class RedisAiGuardHelper {

    public static final int DEFAULT_RATE_LIMIT_PER_MIN = 10;
    public static final int DEFAULT_WINDOW_SECONDS = 60;
    public static final int DEFAULT_CACHE_TTL_SECONDS = 600;

    private static final String SLIDING_WINDOW_LUA =
            "local key = KEYS[1]\n"
                    + "local now = tonumber(ARGV[1])\n"
                    + "local window_ms = tonumber(ARGV[2])\n"
                    + "local limit = tonumber(ARGV[3])\n"
                    + "local member = ARGV[4]\n"
                    + "local ttl_sec = tonumber(ARGV[5])\n"
                    + "redis.call('ZREMRANGEBYSCORE', key, 0, now - window_ms)\n"
                    + "local current = redis.call('ZCARD', key)\n"
                    + "if current >= limit then\n"
                    + "  return 0\n"
                    + "end\n"
                    + "redis.call('ZADD', key, now, member)\n"
                    + "redis.call('EXPIRE', key, ttl_sec)\n"
                    + "return 1";

    private final JedisPool jedisPool;
    private final int maxRequestsPerWindow;
    private final int windowSeconds;
    private final int cacheTtlSeconds;

    public RedisAiGuardHelper(JedisPool jedisPool) {
        this(
                jedisPool,
                AiEnvConfig.getInt("AI_RATE_LIMIT_PER_MIN", "ai.rate-limit.per-min", DEFAULT_RATE_LIMIT_PER_MIN),
                AiEnvConfig.getInt("AI_RATE_LIMIT_WINDOW_SEC", "ai.rate-limit.window-sec", DEFAULT_WINDOW_SECONDS),
                AiEnvConfig.getInt("AI_QA_CACHE_TTL_SEC", "ai.qa-cache.ttl-sec", DEFAULT_CACHE_TTL_SECONDS)
        );
    }

    public RedisAiGuardHelper(JedisPool jedisPool, int maxRequestsPerWindow, int windowSeconds, int cacheTtlSeconds) {
        this.jedisPool = jedisPool;
        this.maxRequestsPerWindow = maxRequestsPerWindow <= 0 ? DEFAULT_RATE_LIMIT_PER_MIN : maxRequestsPerWindow;
        this.windowSeconds = windowSeconds <= 0 ? DEFAULT_WINDOW_SECONDS : windowSeconds;
        this.cacheTtlSeconds = cacheTtlSeconds <= 0 ? DEFAULT_CACHE_TTL_SECONDS : cacheTtlSeconds;
    }

    /**
     * 检查并占用一次滑动窗口限流配额。
     *
     * @return true=允许放行；false=超过限流阈值
     */
    public boolean tryAcquireRateLimit(String subjectId) {
        if (jedisPool == null || subjectId == null || subjectId.trim().isEmpty()) {
            return true;
        }
        String key = "AI:RL:SLIDING:" + subjectId.trim();
        long nowMs = System.currentTimeMillis();
        long windowMs = windowSeconds * 1000L;
        String uniqueMember = nowMs + "-" + UUID.randomUUID().toString().substring(0, 8);
        try (Jedis jedis = jedisPool.getResource()) {
            Object res = jedis.eval(
                    SLIDING_WINDOW_LUA,
                    Collections.singletonList(key),
                    Arrays.asList(
                            String.valueOf(nowMs),
                            String.valueOf(windowMs),
                            String.valueOf(maxRequestsPerWindow),
                            uniqueMember,
                            String.valueOf(windowSeconds + 5)
                    )
            );
            if (res instanceof Number) {
                return ((Number) res).longValue() == 1L;
            }
            return true;
        } catch (Exception ignored) {
            return true;
        }
    }

    /**
     * 规范化通用科普问题并结合模板版本号生成确定性缓存 Key。
     */
    public String buildGeneralQaCacheKey(String normalizedQuestion, Integer promptVersion) {
        String q = normalizeQuestion(normalizedQuestion);
        int ver = promptVersion == null ? 1 : promptVersion;
        String hash = DigestUtils.sha256Hex(q);
        return "AI:QA:CACHE:v" + ver + ":" + hash;
    }

    public String normalizeQuestion(String question) {
        if (question == null) {
            return "";
        }
        return question.trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[\\s\\p{Punct}，。！？、；：“”‘’（）【】]+", "");
    }

    public AiHealthChatResponse getCachedResponse(String cacheKey) {
        if (jedisPool == null || cacheKey == null || cacheKey.trim().isEmpty()) {
            return null;
        }
        try (Jedis jedis = jedisPool.getResource()) {
            String json = jedis.get(cacheKey);
            if (json == null || json.trim().isEmpty()) {
                return null;
            }
            AiHealthChatResponse resp = JSON.parseObject(json, AiHealthChatResponse.class);
            if (resp != null) {
                resp.setCached(true);
            }
            return resp;
        } catch (Exception ignored) {
            return null;
        }
    }

    public void putCachedResponse(String cacheKey, AiHealthChatResponse response) {
        if (jedisPool == null || cacheKey == null || cacheKey.trim().isEmpty() || response == null) {
            return;
        }
        try (Jedis jedis = jedisPool.getResource()) {
            String json = JSON.toJSONString(response);
            jedis.setex(cacheKey, cacheTtlSeconds, json);
        } catch (Exception ignored) {
        }
    }

    public int getMaxRequestsPerWindow() {
        return maxRequestsPerWindow;
    }

    public int getWindowSeconds() {
        return windowSeconds;
    }

    public int getCacheTtlSeconds() {
        return cacheTtlSeconds;
    }
}
