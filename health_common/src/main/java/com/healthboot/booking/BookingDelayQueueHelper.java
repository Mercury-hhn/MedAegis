package com.healthboot.booking;

import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * 基于 Redis ZSET + Lua 的预约超时延迟队列：
 * - score 为到期时间戳（Epoch ms），member 为 "<orderId>:<memberId>"；
 * - 消费侧通过单条 Lua 脚本原子执行 ZRANGEBYSCORE + ZREM，多实例部署下零重复消费。
 */
public class BookingDelayQueueHelper {

    public static final String DEFAULT_DELAY_QUEUE_KEY = "ORDER:DELAY:UNCONFIRMED";

    private static final String POLL_DUE_LUA =
            "local key = KEYS[1]\n"
                    + "local now = tonumber(ARGV[1])\n"
                    + "local limit = tonumber(ARGV[2])\n"
                    + "local items = redis.call('ZRANGEBYSCORE', key, '-inf', now, 'LIMIT', 0, limit)\n"
                    + "if #items > 0 then\n"
                    + "  redis.call('ZREM', key, unpack(items))\n"
                    + "end\n"
                    + "return items";

    private final JedisPool jedisPool;
    private final String queueKey;

    public BookingDelayQueueHelper(JedisPool jedisPool) {
        this(jedisPool, DEFAULT_DELAY_QUEUE_KEY);
    }

    public BookingDelayQueueHelper(JedisPool jedisPool, String queueKey) {
        this.jedisPool = jedisPool;
        this.queueKey = (queueKey == null || queueKey.trim().isEmpty()) ? DEFAULT_DELAY_QUEUE_KEY : queueKey.trim();
    }

    public static String encodeMember(Integer orderId, Integer memberId) {
        return (orderId == null ? 0 : orderId) + ":" + (memberId == null ? 0 : memberId);
    }

    public void enqueue(Integer orderId, Integer memberId, long expireAtEpochMs) {
        if (jedisPool == null || orderId == null || memberId == null) {
            return;
        }
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.zadd(queueKey, (double) expireAtEpochMs, encodeMember(orderId, memberId));
        } catch (Exception ignored) {
        }
    }

    public void remove(Integer orderId, Integer memberId) {
        if (jedisPool == null || orderId == null || memberId == null) {
            return;
        }
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.zrem(queueKey, encodeMember(orderId, memberId));
        } catch (Exception ignored) {
        }
    }

    @SuppressWarnings("unchecked")
    public List<String> pollDueItems(long nowEpochMs, int batchSize) {
        if (jedisPool == null) {
            return Collections.emptyList();
        }
        int limit = batchSize <= 0 ? 50 : Math.min(batchSize, 500);
        try (Jedis jedis = jedisPool.getResource()) {
            Object raw = jedis.eval(
                    POLL_DUE_LUA,
                    Collections.singletonList(queueKey),
                    Arrays.asList(String.valueOf(nowEpochMs), String.valueOf(limit))
            );
            if (raw instanceof List) {
                List<?> rawList = (List<?>) raw;
                List<String> out = new ArrayList<>(rawList.size());
                for (Object item : rawList) {
                    if (item != null) {
                        out.add(String.valueOf(item));
                    }
                }
                return out;
            }
            return Collections.emptyList();
        } catch (Exception ignored) {
            return Collections.emptyList();
        }
    }

    public long pendingCount() {
        if (jedisPool == null) {
            return 0L;
        }
        try (Jedis jedis = jedisPool.getResource()) {
            Long cnt = jedis.zcard(queueKey);
            return cnt == null ? 0L : cnt;
        } catch (Exception ignored) {
            return 0L;
        }
    }

    public String getQueueKey() {
        return queueKey;
    }
}
