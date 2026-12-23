package com.healthboot.ai;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import org.junit.Assert;
import org.junit.Test;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Phase V3-1 单元测试与故障注入基准：
 * 1. 无锁熔断器状态机（CLOSED -> OPEN -> HALF_OPEN -> CLOSED / OPEN）与半开并发探测限流；
 * 2. 主模型 400ms+503 故障注入：对比无熔断 vs 开启熔断的真实 P50/P95 延迟与主节点冲击次数；
 * 3. Redis 每日 Token 软/硬预算守卫（ALLOW -> SOFT_DEGRADE -> HARD_LIMIT_LOCAL_FALLBACK）。
 */
public class LlmCircuitBreakerAndBudgetTest {

    @Test
    public void testCircuitBreakerLifecycleAndHalfOpenConcurrency() throws Exception {
        final AtomicLong fakeNow = new AtomicLong(1_000_000L);
        final LlmCircuitBreaker breaker = new LlmCircuitBreaker("test-primary", 3, 5000L, 1, fakeNow::get);

        Assert.assertEquals(LlmCircuitBreaker.State.CLOSED, breaker.getState());
        Assert.assertTrue(breaker.allowRequest());
        breaker.recordFailure();
        breaker.recordFailure();
        Assert.assertEquals(LlmCircuitBreaker.State.CLOSED, breaker.getState());

        // 第 3 次失败触发熔断 OPEN
        breaker.recordFailure();
        Assert.assertEquals(LlmCircuitBreaker.State.OPEN, breaker.getState());
        Assert.assertFalse(breaker.allowRequest());
        Assert.assertEquals(1L, breaker.getTotalShortCircuited());

        // 时间推进 5s，16 个并发线程同时争抢 HALF_OPEN 探测名额，仅允许 1 个放行
        fakeNow.addAndGet(5001L);
        ExecutorService pool = Executors.newFixedThreadPool(16);
        final CountDownLatch startLatch = new CountDownLatch(1);
        final CountDownLatch doneLatch = new CountDownLatch(16);
        final AtomicInteger allowedProbes = new AtomicInteger(0);
        for (int i = 0; i < 16; i++) {
            pool.submit(() -> {
                try {
                    startLatch.await();
                    if (breaker.allowRequest()) {
                        allowedProbes.incrementAndGet();
                    }
                } catch (InterruptedException ignored) {
                } finally {
                    doneLatch.countDown();
                }
            });
        }
        startLatch.countDown();
        Assert.assertTrue(doneLatch.await(5, TimeUnit.SECONDS));
        pool.shutdownNow();

        Assert.assertEquals(1, allowedProbes.get());
        Assert.assertEquals(LlmCircuitBreaker.State.HALF_OPEN, breaker.getState());

        // 半开探测失败 -> 立即重新打开 OPEN
        breaker.recordFailure();
        Assert.assertEquals(LlmCircuitBreaker.State.OPEN, breaker.getState());
        Assert.assertFalse(breaker.allowRequest());

        // 再次等待窗口到期，半开探测成功 -> 恢复 CLOSED
        fakeNow.addAndGet(5001L);
        Assert.assertTrue(breaker.allowRequest());
        Assert.assertEquals(LlmCircuitBreaker.State.HALF_OPEN, breaker.getState());
        breaker.recordSuccess();
        Assert.assertEquals(LlmCircuitBreaker.State.CLOSED, breaker.getState());
        Assert.assertEquals(0, breaker.getConsecutiveFailures());
    }

    @Test
    public void testFaultInjectionBenchmarkCircuitBreakerLatencyDrop() throws Exception {
        final AtomicInteger primaryHitsNoCb = new AtomicInteger(0);
        final AtomicInteger primaryHitsWithCb = new AtomicInteger(0);
        final AtomicInteger activePhase = new AtomicInteger(0); // 0=no-cb, 1=with-cb

        HttpServer faultyPrimary = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        faultyPrimary.createContext("/v1/chat/completions", new HttpHandler() {
            @Override
            public void handle(HttpExchange exchange) throws IOException {
                if (activePhase.get() == 0) {
                    primaryHitsNoCb.incrementAndGet();
                } else {
                    primaryHitsWithCb.incrementAndGet();
                }
                try {
                    Thread.sleep(250L);
                } catch (InterruptedException ignored) {
                }
                byte[] err = "{\"error\":\"primary_upstream_503\"}".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(503, err.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(err);
                }
            }
        });
        faultyPrimary.start();

        HttpServer healthyBackup = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        healthyBackup.createContext("/v1/chat/completions", new HttpHandler() {
            @Override
            public void handle(HttpExchange exchange) throws IOException {
                String okJson = "{\"model\":\"backup-fast-v3\","
                        + "\"choices\":[{\"message\":{\"content\":\"{\\\"summary\\\":\\\"ok\\\"}\"}}],"
                        + "\"usage\":{\"prompt_tokens\":120,\"completion_tokens\":45}}";
                byte[] bytes = okJson.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
            }
        });
        healthyBackup.start();

        try {
            String primaryUrl = "http://127.0.0.1:" + faultyPrimary.getAddress().getPort() + "/v1/chat/completions";
            String backupUrl = "http://127.0.0.1:" + healthyBackup.getAddress().getPort() + "/v1/chat/completions";
            List<LlmProviderRouter.ProviderEndpoint> endpoints = Arrays.asList(
                    new LlmProviderRouter.ProviderEndpoint("faulty-primary", primaryUrl, "k1", "m1", 2000, 3000),
                    new LlmProviderRouter.ProviderEndpoint("healthy-backup", backupUrl, "k2", "backup-fast-v3", 2000, 3000)
            );

            int totalRequests = 12;

            // 基线组：关闭熔断器
            activePhase.set(0);
            LlmProviderRouter routerNoCb = new LlmProviderRouter(endpoints, false, 3, 15000L, 1, System::currentTimeMillis);
            List<Long> noCbLatencies = new ArrayList<>();
            for (int i = 0; i < totalRequests; i++) {
                long s = System.currentTimeMillis();
                LlmGatewayClient.LlmCallResult res = routerNoCb.chat("sys", "q-" + i);
                noCbLatencies.add(System.currentTimeMillis() - s);
                Assert.assertEquals("healthy-backup", res.getProviderName());
                Assert.assertTrue(res.isFallbackUsed());
            }

            // 实验组：开启熔断器（连续 3 次失败后熔断 15s）
            activePhase.set(1);
            LlmProviderRouter routerWithCb = new LlmProviderRouter(endpoints, true, 3, 15000L, 1, System::currentTimeMillis);
            List<Long> withCbLatencies = new ArrayList<>();
            for (int i = 0; i < totalRequests; i++) {
                long s = System.currentTimeMillis();
                LlmGatewayClient.LlmCallResult res = routerWithCb.chat("sys", "q-" + i);
                withCbLatencies.add(System.currentTimeMillis() - s);
                Assert.assertEquals("healthy-backup", res.getProviderName());
                Assert.assertTrue(res.isFallbackUsed());
            }

            long noCbP50 = percentile(noCbLatencies, 0.50);
            long noCbAvg = average(noCbLatencies);
            long withCbP50 = percentile(withCbLatencies, 0.50);
            long withCbAvg = average(withCbLatencies);

            // 熔断后仅观察稳态短路请求的 P95（第 4~12 次）
            List<Long> steadyAfterOpen = withCbLatencies.subList(3, totalRequests);
            long steadyP95 = percentile(steadyAfterOpen, 0.95);

            System.out.println("[V3-1 Fault-Injection Benchmark] requests=" + totalRequests
                    + " | NO_CB: primaryHits=" + primaryHitsNoCb.get() + ", p50=" + noCbP50 + "ms, avg=" + noCbAvg + "ms"
                    + " | WITH_CB: primaryHits=" + primaryHitsWithCb.get() + ", p50=" + withCbP50 + "ms, avg=" + withCbAvg
                    + "ms, steadyP95=" + steadyP95 + "ms, shortCircuited="
                    + routerWithCb.getBreaker("faulty-primary").getTotalShortCircuited());

            Assert.assertEquals(totalRequests, primaryHitsNoCb.get());
            Assert.assertEquals(3, primaryHitsWithCb.get());
            Assert.assertEquals(totalRequests - 3, routerWithCb.getBreaker("faulty-primary").getTotalShortCircuited());
            Assert.assertEquals(LlmCircuitBreaker.State.OPEN, routerWithCb.getBreaker("faulty-primary").getState());
            Assert.assertTrue("Expected circuit breaker P50 (" + withCbP50 + "ms) << no-CB P50 (" + noCbP50 + "ms)",
                    withCbP50 * 3 < noCbP50);
            Assert.assertTrue("Expected steady-state short-circuit P95 (" + steadyP95 + "ms) < 80ms", steadyP95 < 80L);
        } finally {
            faultyPrimary.stop(0);
            healthyBackup.stop(0);
        }
    }

    @Test
    public void testDailyTokenBudgetGuardLifecycleWithRedis() {
        JedisPool pool = connectLocalRedisIfAvailable();
        if (pool == null) {
            System.out.println("[V3-1] Local Redis unavailable; skipping live Redis budget test.");
            return;
        }
        String prefix = "AI:BUDGET:TEST:" + UUID.randomUUID().toString().substring(0, 8);
        String today = new SimpleDateFormat("yyyy-MM-dd").format(new Date());
        AiTokenBudgetGuard guard = new AiTokenBudgetGuard(pool, 1000L, 2000L, 1.0, 2.0, prefix);
        try {
            Assert.assertEquals(AiTokenBudgetGuard.BudgetDecision.ALLOW, guard.evaluateToday());
            Assert.assertEquals(0L, guard.getTodayUsedTokens());

            guard.recordUsage(400, 200); // 600 tokens
            Assert.assertEquals(AiTokenBudgetGuard.BudgetDecision.ALLOW, guard.evaluateToday());

            guard.recordUsage(300, 200); // 1100 tokens -> SOFT_DEGRADE
            Assert.assertEquals(AiTokenBudgetGuard.BudgetDecision.SOFT_DEGRADE, guard.evaluateToday());

            guard.recordUsage(600, 400); // 2100 tokens -> HARD_LIMIT_LOCAL_FALLBACK
            Assert.assertEquals(AiTokenBudgetGuard.BudgetDecision.HARD_LIMIT_LOCAL_FALLBACK, guard.evaluateToday());

            Map<String, Object> snap = guard.getDailySnapshot();
            Assert.assertEquals(2100L, ((Number) snap.get("usedTokens")).longValue());
            Assert.assertEquals("HARD_LIMIT_LOCAL_FALLBACK", snap.get("status"));
            Assert.assertTrue(((Number) snap.get("estimatedCostCny")).doubleValue() > 0.0);
        } finally {
            try (Jedis j = pool.getResource()) {
                j.del(guard.tokenKeyFor(today), guard.costKeyFor(today));
            } catch (Exception ignored) {
            }
            pool.close();
        }
    }

    private JedisPool connectLocalRedisIfAvailable() {
        int[] ports = new int[] {
                AiEnvConfig.getInt("HEALTH_REDIS_PORT", "spring.redis.port", 6380),
                6380,
                6379
        };
        String password = AiEnvConfig.get("HEALTH_REDIS_PASSWORD", "spring.redis.password", "123456");
        for (int port : ports) {
            JedisPoolConfig cfg = new JedisPoolConfig();
            cfg.setMaxTotal(8);
            JedisPool pool = new JedisPool(cfg, "127.0.0.1", port, 1500, password);
            try (Jedis j = pool.getResource()) {
                if ("PONG".equalsIgnoreCase(j.ping())) {
                    return pool;
                }
            } catch (Exception ignored) {
                pool.close();
            }
        }
        return null;
    }

    private long percentile(List<Long> values, double p) {
        List<Long> sorted = new ArrayList<>(values);
        Collections.sort(sorted);
        int idx = (int) Math.ceil(p * sorted.size()) - 1;
        idx = Math.max(0, Math.min(idx, sorted.size() - 1));
        return sorted.get(idx);
    }

    private long average(List<Long> values) {
        long sum = 0;
        for (long v : values) {
            sum += v;
        }
        return values.isEmpty() ? 0L : Math.round((double) sum / values.size());
    }
}
