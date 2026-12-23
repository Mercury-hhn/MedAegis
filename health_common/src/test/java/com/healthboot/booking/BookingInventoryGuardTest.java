package com.healthboot.booking;

import com.healthboot.ai.AiEnvConfig;
import org.junit.Assert;
import org.junit.Test;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Phase 4 并发单元测试：
 * 在真实本地 Redis 上验证 Lua 原子预扣 0 超卖、幂等令牌 16 并发仅 1 次消费成功、回补受上限保护。
 */
public class BookingInventoryGuardTest {

    @Test
    public void testConcurrentLuaPreDeductZeroOversellAndIdempotencyToken() throws Exception {
        JedisPool pool = connectLocalRedisIfRunning();
        if (pool == null) {
            System.out.println("[SKIP] Local Redis not running on 6379/6380");
            return;
        }
        String testDate = "2099-12-" + String.format("%02d", (int) (Math.random() * 20) + 1);
        String stockKey = BookingInventoryGuard.stockKey(testDate);
        BookingInventoryGuard guard = new BookingInventoryGuard(pool);
        ExecutorService executor = Executors.newFixedThreadPool(32);
        try {
            try (Jedis j = pool.getResource()) {
                j.del(stockKey);
            }

            // 1. 32 并发抢 10 个名额 -> 严格等于 10 次成功、22 次售罄、Redis 余量 == 0
            final int capacity = 10;
            final int threads = 32;
            final CountDownLatch startGate = new CountDownLatch(1);
            final AtomicInteger deducted = new AtomicInteger(0);
            final AtomicInteger soldOut = new AtomicInteger(0);
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(executor.submit(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            startGate.await();
                            BookingInventoryGuard.PreDeductResult r = guard.preDeductStock(testDate, () -> capacity);
                            if (r == BookingInventoryGuard.PreDeductResult.DEDUCTED) {
                                deducted.incrementAndGet();
                            } else if (r == BookingInventoryGuard.PreDeductResult.SOLD_OUT) {
                                soldOut.incrementAndGet();
                            }
                        } catch (InterruptedException ignored) {
                        }
                    }
                }));
            }
            startGate.countDown();
            for (Future<?> f : futures) {
                f.get();
            }

            Assert.assertEquals("并发预扣必须严格等于库存上限 10（0 超卖、0 少卖）", capacity, deducted.get());
            Assert.assertEquals(threads - capacity, soldOut.get());
            Assert.assertEquals(Integer.valueOf(0), guard.getCachedStock(testDate));

            // 2. 回补测试：归还 1 个名额后余量变成 1；同步校准上限后多次归还不超上限
            guard.releaseStock(testDate, capacity);
            Assert.assertEquals(Integer.valueOf(1), guard.getCachedStock(testDate));
            guard.syncStock(testDate, capacity);
            guard.releaseStock(testDate, capacity);
            Assert.assertEquals("回补不得超过当日最大号源", Integer.valueOf(capacity), guard.getCachedStock(testDate));

            // 3. 同一幂等令牌 16 线程并发消费 -> 严格仅 1 次成功
            final String subject = "MEMBER:82";
            final String token = guard.issueIdempotencyToken(subject, 120);
            final CountDownLatch tokenGate = new CountDownLatch(1);
            final AtomicInteger consumed = new AtomicInteger(0);
            List<Future<Boolean>> tokenFutures = new ArrayList<>();
            for (int i = 0; i < 16; i++) {
                tokenFutures.add(executor.submit(new Callable<Boolean>() {
                    @Override
                    public Boolean call() throws Exception {
                        tokenGate.await();
                        boolean ok = guard.consumeIdempotencyToken(token, subject);
                        if (ok) {
                            consumed.incrementAndGet();
                        }
                        return ok;
                    }
                }));
            }
            tokenGate.countDown();
            for (Future<Boolean> f : tokenFutures) {
                f.get();
            }
            Assert.assertEquals("同一幂等令牌高并发下严格只能消费 1 次", 1, consumed.get());
            Assert.assertFalse("错误 subject 不应消费成功", guard.consumeIdempotencyToken("IDEM_" + UUID.randomUUID(), subject));
        } finally {
            executor.shutdownNow();
            try (Jedis j = pool.getResource()) {
                j.del(stockKey);
            } catch (Exception ignored) {
            }
            pool.close();
        }
    }

    private JedisPool connectLocalRedisIfRunning() {
        String host = AiEnvConfig.get("HEALTH_REDIS_HOST", "health.redis.host", "127.0.0.1");
        String password = AiEnvConfig.get("HEALTH_REDIS_PASSWORD", "health.redis.password", "123456");
        int[] candidatePorts = new int[] {
                AiEnvConfig.getInt("HEALTH_REDIS_PORT", "health.redis.port", 6379),
                6380,
                6379
        };
        for (int p : candidatePorts) {
            JedisPool pool = null;
            try {
                pool = new JedisPool(new JedisPoolConfig(), host, p, 1500, password);
                try (Jedis j = pool.getResource()) {
                    if ("PONG".equalsIgnoreCase(j.ping())) {
                        return pool;
                    }
                }
            } catch (Exception ignored) {
                if (pool != null) {
                    try {
                        pool.close();
                    } catch (Exception ignored2) {
                    }
                }
            }
        }
        return null;
    }
}
