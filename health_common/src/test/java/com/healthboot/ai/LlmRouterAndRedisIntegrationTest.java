package com.healthboot.ai;

import com.alibaba.fastjson.JSONObject;
import com.healthboot.dto.AiHealthChatResponse;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Phase 2 集成测试：
 * 1. 基于真实本地 Mock HTTP/SSE Server 验证 OpenAI-compatible 流式推送（分片 delta 回调）；
 * 2. 主 Provider 返回 HTTP 503 自动切换至备 Provider（fallbackUsed=true）；
 * 3. 主 Provider 读超时自动切换至备 Provider；
 * 4. 真实 Redis + Lua 滑动窗口限流（第 N+1 次触发限流）与通用科普问答缓存命中/版本隔离验证。
 */
public class LlmRouterAndRedisIntegrationTest {

    private HttpServer mockServer;
    private int port;

    @Before
    public void setUpServer() throws Exception {
        mockServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        mockServer.setExecutor(Executors.newCachedThreadPool());
        port = mockServer.getAddress().getPort();

        // 1. 模拟主 Provider 503 故障
        mockServer.createContext("/primary-503", new HttpHandler() {
            @Override
            public void handle(HttpExchange exchange) throws IOException {
                writeResponse(exchange, 503, "application/json", "{\"error\":\"upstream overloaded\"}");
            }
        });

        // 2. 模拟主 Provider 读超时（延迟 1500ms，客户端设置 300ms 超时）
        mockServer.createContext("/primary-timeout", new HttpHandler() {
            @Override
            public void handle(HttpExchange exchange) throws IOException {
                try {
                    Thread.sleep(1500);
                } catch (InterruptedException ignored) {
                }
                writeResponse(exchange, 200, "application/json", "{}");
            }
        });

        // 3. 模拟备 Provider 正常同步 JSON 响应
        mockServer.createContext("/backup-sync", new HttpHandler() {
            @Override
            public void handle(HttpExchange exchange) throws IOException {
                String body = "{\"model\":\"backup-model-v2\","
                        + "\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"{\\\"riskLevel\\\":\\\"LOW\\\",\\\"summary\\\":\\\"备模型健康科普正常响应\\\",\\\"abnormalHighlights\\\":[],\\\"actionItems\\\":[\\\"清淡饮食\\\"],\\\"followUpAdvice\\\":\\\"1个月后复查\\\",\\\"citations\\\":[],\\\"disclaimer\\\":\\\"仅供参考，不替代医生诊断。\\\"}\"}}],"
                        + "\"usage\":{\"prompt_tokens\":88,\"completion_tokens\":64}}";
                writeResponse(exchange, 200, "application/json; charset=UTF-8", body);
            }
        });

        // 4. 模拟 SSE 流式响应（多片 delta + [DONE]）
        mockServer.createContext("/stream-ok", new HttpHandler() {
            @Override
            public void handle(HttpExchange exchange) throws IOException {
                exchange.getResponseHeaders().set("Content-Type", "text/event-stream; charset=UTF-8");
                exchange.sendResponseHeaders(200, 0);
                String[] chunks = new String[] {
                        "{\"riskLevel\":\"LOW\",",
                        "\"summary\":\"流式分片测试完成\",",
                        "\"abnormalHighlights\":[],",
                        "\"actionItems\":[\"规律作息\"],",
                        "\"followUpAdvice\":\"定期复查\",",
                        "\"citations\":[],",
                        "\"disclaimer\":\"仅供参考，不替代医生诊断。\"}"
                };
                try (OutputStream os = exchange.getResponseBody()) {
                    for (String c : chunks) {
                        JSONObject delta = new JSONObject();
                        delta.put("content", c);
                        JSONObject choice = new JSONObject();
                        choice.put("delta", delta);
                        JSONObject evt = new JSONObject();
                        evt.put("model", "stream-mock-v2");
                        evt.put("choices", Collections.singletonList(choice));
                        String line = "data: " + evt.toJSONString() + "\n\n";
                        os.write(line.getBytes(StandardCharsets.UTF_8));
                        os.flush();
                    }
                    os.write("data: [DONE]\n\n".getBytes(StandardCharsets.UTF_8));
                    os.flush();
                }
            }
        });

        mockServer.start();
    }

    @After
    public void tearDownServer() {
        if (mockServer != null) {
            mockServer.stop(0);
        }
    }

    @Test
    public void testPrimary503FailoverToBackupProvider() throws Exception {
        LlmProviderRouter.ProviderEndpoint primary = new LlmProviderRouter.ProviderEndpoint(
                "primary-503", "http://127.0.0.1:" + port + "/primary-503", "test-key", "primary-model", 2000, 2000);
        LlmProviderRouter.ProviderEndpoint backup = new LlmProviderRouter.ProviderEndpoint(
                "backup-ok", "http://127.0.0.1:" + port + "/backup-sync", "test-key", "backup-model", 2000, 2000);

        LlmProviderRouter router = new LlmProviderRouter(Arrays.asList(primary, backup));
        LlmGatewayClient.LlmCallResult res = router.chat("sys", "user");

        Assert.assertEquals("backup-ok", res.getProviderName());
        Assert.assertEquals("backup-model-v2", res.getModelName());
        Assert.assertTrue("切换到备 Provider 必须标记 fallbackUsed=true", res.isFallbackUsed());
        Assert.assertEquals(88, res.getPromptTokens());
        Assert.assertEquals(64, res.getCompletionTokens());
        Assert.assertTrue(res.getContent().contains("备模型健康科普正常响应"));
    }

    @Test
    public void testPrimaryTimeoutFailoverToBackupProvider() throws Exception {
        LlmProviderRouter.ProviderEndpoint primarySlow = new LlmProviderRouter.ProviderEndpoint(
                "primary-slow", "http://127.0.0.1:" + port + "/primary-timeout", "test-key", "primary-model", 500, 250);
        LlmProviderRouter.ProviderEndpoint backup = new LlmProviderRouter.ProviderEndpoint(
                "backup-ok", "http://127.0.0.1:" + port + "/backup-sync", "test-key", "backup-model", 2000, 2000);

        LlmProviderRouter router = new LlmProviderRouter(Arrays.asList(primarySlow, backup));
        LlmGatewayClient.LlmCallResult res = router.chat("sys", "user");

        Assert.assertEquals("backup-ok", res.getProviderName());
        Assert.assertTrue(res.isFallbackUsed());
    }

    @Test
    public void testStreamingSseChunkAggregation() throws Exception {
        LlmProviderRouter.ProviderEndpoint streamEp = new LlmProviderRouter.ProviderEndpoint(
                "stream-primary", "http://127.0.0.1:" + port + "/stream-ok", "test-key", "stream-mock", 2000, 3000);
        LlmProviderRouter router = new LlmProviderRouter(Collections.singletonList(streamEp));

        final List<String> receivedDeltas = new ArrayList<>();
        LlmGatewayClient.LlmCallResult res = router.streamChat("sys", "user", new Consumer<String>() {
            @Override
            public void accept(String delta) {
                receivedDeltas.add(delta);
            }
        });

        Assert.assertEquals(7, receivedDeltas.size());
        Assert.assertFalse(res.isFallbackUsed());
        Assert.assertEquals("stream-mock-v2", res.getModelName());
        AiSchemaValidatorAndParser parser = new AiSchemaValidatorAndParser();
        AiSchemaValidatorAndParser.ParseResult<AiHealthChatResponse> parsed = parser.parseAndValidateHealthChat(res.getContent());
        Assert.assertTrue("流式聚合结果应完整通过 Schema 校验", parsed.isValid());
        Assert.assertEquals("流式分片测试完成", parsed.getValue().getSummary());
    }

    @Test
    public void testRedisSlidingWindowRateLimitAndQaCache() {
        JedisPool pool = connectLocalRedisIfRunning();
        if (pool == null) {
            // 若单测环境中无可用 Redis，跳过真实连接断言（在运行期启动 Redis 后必跑）
            System.out.println("[SKIP] Local Redis not running on 6379/6380");
            return;
        }
        String subject = "TEST_RL_" + UUID.randomUUID().toString().substring(0, 8);
        String cacheKeyV1 = null;
        String cacheKeyV2 = null;
        try {
            RedisAiGuardHelper helper = new RedisAiGuardHelper(pool, 3, 60, 120);
            Assert.assertTrue("第1次应放行", helper.tryAcquireRateLimit(subject));
            Assert.assertTrue("第2次应放行", helper.tryAcquireRateLimit(subject));
            Assert.assertTrue("第3次应放行", helper.tryAcquireRateLimit(subject));
            Assert.assertFalse("第4次超过每分钟3次上限必须被Lua滑动窗口拦截", helper.tryAcquireRateLimit(subject));

            // 通用科普缓存：相同语义问题（标点/空格不同）命中同一 key，不同模板版本隔离
            cacheKeyV1 = helper.buildGeneralQaCacheKey("空腹血糖偏高，需要注意什么？", 1);
            String sameQuestionKey = helper.buildGeneralQaCacheKey("  空腹血糖偏高 需要注意什么 ", 1);
            cacheKeyV2 = helper.buildGeneralQaCacheKey("空腹血糖偏高，需要注意什么？", 2);
            Assert.assertEquals(cacheKeyV1, sameQuestionKey);
            Assert.assertNotEquals("Prompt 版本升级后缓存 Key 必须自动隔离", cacheKeyV1, cacheKeyV2);

            AiHealthChatResponse resp = new AiHealthChatResponse();
            resp.setRiskLevel("LOW");
            resp.setSummary("Redis 通用科普缓存命中验证");
            resp.setDisclaimer(MedicalOutputGuardrailService.STANDARD_DISCLAIMER);
            helper.putCachedResponse(cacheKeyV1, resp);

            AiHealthChatResponse hit = helper.getCachedResponse(sameQuestionKey);
            Assert.assertNotNull(hit);
            Assert.assertTrue(hit.isCached());
            Assert.assertEquals("Redis 通用科普缓存命中验证", hit.getSummary());
            Assert.assertNull("不同版本不应串读旧缓存", helper.getCachedResponse(cacheKeyV2));
        } finally {
            try (Jedis j = pool.getResource()) {
                j.del("AI:RL:SLIDING:" + subject);
                if (cacheKeyV1 != null) {
                    j.del(cacheKeyV1);
                }
                if (cacheKeyV2 != null) {
                    j.del(cacheKeyV2);
                }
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

    private void writeResponse(HttpExchange exchange, int code, String contentType, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
