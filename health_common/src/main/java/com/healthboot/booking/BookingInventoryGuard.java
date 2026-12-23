package com.healthboot.booking;

import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;
import java.util.function.IntSupplier;

/**
 * 体检预约高并发防超卖与幂等令牌核心守卫（Redis + Lua）：
 * 1. 一次性幂等令牌签发与 Lua 原子消费（防止前端连点/网络重放双单）；
 * 2. Redis + Lua 原子预扣号源库存（余量 > 0 才 DECR，拦截穿透 MySQL 的超额流量）；
 * 3. 事务异常/取消/改期时 Lua 原子回补（受 maxNumber 上限保护）与后台号源校准同步。
 */
public class BookingInventoryGuard {

    public static final int DEFAULT_TOKEN_TTL_SECONDS = 300;
    public static final int DEFAULT_STOCK_TTL_SECONDS = 86400;

    private static final String CONSUME_IDEMPOTENCY_TOKEN_LUA =
            "local cur = redis.call('GET', KEYS[1])\n"
                    + "if not cur then return 0 end\n"
                    + "if ARGV[1] ~= '' and cur ~= ARGV[1] then return 0 end\n"
                    + "redis.call('DEL', KEYS[1])\n"
                    + "return 1";

    private static final String PRE_DEDUCT_STOCK_LUA =
            "local val = redis.call('GET', KEYS[1])\n"
                    + "if not val then return -2 end\n"
                    + "local n = tonumber(val)\n"
                    + "if not n or n <= 0 then return 0 end\n"
                    + "redis.call('DECR', KEYS[1])\n"
                    + "return 1";

    private static final String RELEASE_STOCK_LUA =
            "local val = redis.call('GET', KEYS[1])\n"
                    + "if not val then return 0 end\n"
                    + "local n = tonumber(val)\n"
                    + "local maxN = tonumber(ARGV[1])\n"
                    + "if not n then return 0 end\n"
                    + "if maxN and maxN > 0 and n >= maxN then return n end\n"
                    + "return redis.call('INCR', KEYS[1])";

    private static final String RELEASE_LOCK_LUA =
            "if redis.call('GET', KEYS[1]) == ARGV[1] then return redis.call('DEL', KEYS[1]) else return 0 end";

    private final JedisPool jedisPool;

    public BookingInventoryGuard(JedisPool jedisPool) {
        this.jedisPool = jedisPool;
    }

    public static String stockKey(String orderDateStr) {
        return "ORDER:STOCK:" + (orderDateStr == null ? "" : orderDateStr.trim());
    }

    public static String idempotencyKey(String token) {
        return "ORDER:IDEM:" + (token == null ? "" : token.trim());
    }

    /**
     * 签发一次性预约幂等令牌（TTL 默认 5 分钟）。
     */
    public String issueIdempotencyToken(String subjectKey, int ttlSeconds) {
        String token = "IDEM_" + UUID.randomUUID().toString().replace("-", "");
        if (jedisPool == null) {
            return token;
        }
        int ttl = ttlSeconds <= 0 ? DEFAULT_TOKEN_TTL_SECONDS : ttlSeconds;
        String val = (subjectKey == null || subjectKey.trim().isEmpty()) ? "ANY" : subjectKey.trim();
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.setex(idempotencyKey(token), ttl, val);
            return token;
        } catch (Exception ex) {
            throw new IllegalStateException("签发预约幂等令牌失败：" + ex.getMessage(), ex);
        }
    }

    /**
     * Lua 原子校验并消费幂等令牌：成功仅一次，重复请求必返回 false。
     */
    public boolean consumeIdempotencyToken(String token, String expectedSubject) {
        if (token == null || token.trim().isEmpty()) {
            return false;
        }
        if (jedisPool == null) {
            return true;
        }
        String subjectArg = (expectedSubject == null) ? "" : expectedSubject.trim();
        try (Jedis jedis = jedisPool.getResource()) {
            Object res = jedis.eval(
                    CONSUME_IDEMPOTENCY_TOKEN_LUA,
                    Collections.singletonList(idempotencyKey(token)),
                    Collections.singletonList(subjectArg)
            );
            return res instanceof Number && ((Number) res).longValue() == 1L;
        } catch (Exception ignored) {
            return false;
        }
    }

    /**
     * Redis + Lua 原子预扣号源库存：
     * - 未命中缓存时通过分布式短锁安全懒加载 MySQL 当前余量；
     * - 余量 > 0 原子 DECR 返回 DEDUCTED；余量 <= 0 立即返回 SOLD_OUT；
     * - Redis 故障时返回 REDIS_UNAVAILABLE，交由 MySQL 条件更新乐观锁兜底。
     */
    public PreDeductResult preDeductStock(String orderDateStr, IntSupplier dbRemainingSupplier) {
        if (jedisPool == null || orderDateStr == null || orderDateStr.trim().isEmpty()) {
            return PreDeductResult.REDIS_UNAVAILABLE;
        }
        String key = stockKey(orderDateStr);
        String initLockKey = "LOCK:STOCK:INIT:" + orderDateStr.trim();
        try (Jedis jedis = jedisPool.getResource()) {
            for (int attempt = 0; attempt < 15; attempt++) {
                Object evalRes = jedis.eval(PRE_DEDUCT_STOCK_LUA, Collections.singletonList(key), Collections.<String>emptyList());
                long code = (evalRes instanceof Number) ? ((Number) evalRes).longValue() : -99L;
                if (code == 1L) {
                    return PreDeductResult.DEDUCTED;
                }
                if (code == 0L) {
                    return PreDeductResult.SOLD_OUT;
                }
                if (code == -2L) {
                    // 缓存未初始化：加短锁从 MySQL 懒加载剩余库存
                    String lockToken = UUID.randomUUID().toString();
                    String locked = jedis.set(initLockKey, lockToken, "NX", "EX", 5);
                    if ("OK".equalsIgnoreCase(locked)) {
                        try {
                            if (jedis.get(key) == null) {
                                int remain = dbRemainingSupplier == null ? 0 : Math.max(0, dbRemainingSupplier.getAsInt());
                                jedis.setex(key, DEFAULT_STOCK_TTL_SECONDS, String.valueOf(remain));
                            }
                        } finally {
                            try {
                                jedis.eval(RELEASE_LOCK_LUA, Collections.singletonList(initLockKey), Collections.singletonList(lockToken));
                            } catch (Exception ignored) {
                            }
                        }
                    } else {
                        try {
                            Thread.sleep(15L);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            break;
                        }
                    }
                    continue;
                }
                return PreDeductResult.REDIS_UNAVAILABLE;
            }
            return PreDeductResult.REDIS_UNAVAILABLE;
        } catch (Exception ignored) {
            return PreDeductResult.REDIS_UNAVAILABLE;
        }
    }

    /**
     * 异常回滚 / 取消预约 / 改期释放旧日期时原子归还 1 个 Redis 号源（受 maxNumber 上限保护）。
     */
    public void releaseStock(String orderDateStr, int maxNumber) {
        if (jedisPool == null || orderDateStr == null || orderDateStr.trim().isEmpty()) {
            return;
        }
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.eval(
                    RELEASE_STOCK_LUA,
                    Collections.singletonList(stockKey(orderDateStr)),
                    Collections.singletonList(String.valueOf(Math.max(0, maxNumber)))
            );
        } catch (Exception ignored) {
        }
    }

    /**
     * 后台修改某日号源或兜底校准时同步 Redis 剩余库存。
     */
    public void syncStock(String orderDateStr, int remaining) {
        if (jedisPool == null || orderDateStr == null || orderDateStr.trim().isEmpty()) {
            return;
        }
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.setex(stockKey(orderDateStr), DEFAULT_STOCK_TTL_SECONDS, String.valueOf(Math.max(0, remaining)));
        } catch (Exception ignored) {
        }
    }

    public Integer getCachedStock(String orderDateStr) {
        if (jedisPool == null || orderDateStr == null || orderDateStr.trim().isEmpty()) {
            return null;
        }
        try (Jedis jedis = jedisPool.getResource()) {
            String val = jedis.get(stockKey(orderDateStr));
            if (val == null) {
                return null;
            }
            return Integer.valueOf(val.trim());
        } catch (Exception ignored) {
            return null;
        }
    }

    public enum PreDeductResult {
        DEDUCTED,
        SOLD_OUT,
        REDIS_UNAVAILABLE
    }
}
