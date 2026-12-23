package com.healthboot.ai;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.healthboot.observability.TraceIdContext;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/**
 * 多模型容灾路由器（LlmProviderRouter V3）：
 * - 支持主 Provider（如 DeepSeek）-> 备 Provider（OpenAI 兼容端点）自动故障切换；
 * - 内置 Provider 级无锁原子状态机熔断器（CLOSED / OPEN / HALF_OPEN），主模型故障期零超时开销直切备路；
 * - 支持软预算模式（preferBackup=true）优先路由低成本备模型；
 * - 精准采集首字延迟（TTFT）、Token 用量并向上游透传 X-Trace-Id。
 */
public class LlmProviderRouter implements LlmGatewayClient {

    public static final String DEFAULT_PRIMARY_URL = "https://api.deepseek.com/v1/chat/completions";
    public static final String DEFAULT_PRIMARY_MODEL = "deepseek-chat";

    private static final ConcurrentHashMap<String, LlmCircuitBreaker> GLOBAL_BREAKERS = new ConcurrentHashMap<>();

    private final List<ProviderEndpoint> endpoints;
    private final boolean dynamicEnvMode;
    private final boolean circuitBreakerEnabled;
    private final int failureThreshold;
    private final long openDurationMs;
    private final int halfOpenMaxProbes;
    private final LongSupplier clockMs;
    private final ConcurrentHashMap<String, LlmCircuitBreaker> breakerRegistry;

    public LlmProviderRouter() {
        this.endpoints = null;
        this.dynamicEnvMode = true;
        this.circuitBreakerEnabled = true;
        this.failureThreshold = AiEnvConfig.getInt("AI_CB_FAILURE_THRESHOLD", "ai.cb.failure-threshold", LlmCircuitBreaker.DEFAULT_FAILURE_THRESHOLD);
        this.openDurationMs = AiEnvConfig.getInt("AI_CB_OPEN_DURATION_MS", "ai.cb.open-duration-ms", (int) LlmCircuitBreaker.DEFAULT_OPEN_DURATION_MS);
        this.halfOpenMaxProbes = AiEnvConfig.getInt("AI_CB_HALF_OPEN_PROBES", "ai.cb.half-open-probes", LlmCircuitBreaker.DEFAULT_HALF_OPEN_MAX_PROBES);
        this.clockMs = System::currentTimeMillis;
        this.breakerRegistry = GLOBAL_BREAKERS;
    }

    public LlmProviderRouter(List<ProviderEndpoint> endpoints) {
        this(endpoints, true, LlmCircuitBreaker.DEFAULT_FAILURE_THRESHOLD,
                LlmCircuitBreaker.DEFAULT_OPEN_DURATION_MS, LlmCircuitBreaker.DEFAULT_HALF_OPEN_MAX_PROBES,
                System::currentTimeMillis);
    }

    public LlmProviderRouter(List<ProviderEndpoint> endpoints,
                             boolean circuitBreakerEnabled,
                             int failureThreshold,
                             long openDurationMs,
                             int halfOpenMaxProbes,
                             LongSupplier clockMs) {
        this.endpoints = endpoints == null ? new ArrayList<ProviderEndpoint>() : new ArrayList<>(endpoints);
        this.dynamicEnvMode = false;
        this.circuitBreakerEnabled = circuitBreakerEnabled;
        this.failureThreshold = failureThreshold <= 0 ? LlmCircuitBreaker.DEFAULT_FAILURE_THRESHOLD : failureThreshold;
        this.openDurationMs = openDurationMs <= 0 ? LlmCircuitBreaker.DEFAULT_OPEN_DURATION_MS : openDurationMs;
        this.halfOpenMaxProbes = halfOpenMaxProbes <= 0 ? LlmCircuitBreaker.DEFAULT_HALF_OPEN_MAX_PROBES : halfOpenMaxProbes;
        this.clockMs = clockMs == null ? System::currentTimeMillis : clockMs;
        this.breakerRegistry = new ConcurrentHashMap<>();
    }

    public static List<Map<String, Object>> snapshotGlobalCircuitBreakers() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (LlmCircuitBreaker cb : GLOBAL_BREAKERS.values()) {
            list.add(cb.snapshot());
        }
        return list;
    }

    public static ConcurrentHashMap<String, LlmCircuitBreaker> getGlobalBreakers() {
        return GLOBAL_BREAKERS;
    }

    public List<Map<String, Object>> snapshotCircuitBreakers() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (LlmCircuitBreaker cb : breakerRegistry.values()) {
            list.add(cb.snapshot());
        }
        return list;
    }

    public LlmCircuitBreaker getBreaker(String providerName) {
        String key = (providerName == null || providerName.trim().isEmpty()) ? "default" : providerName.trim();
        return breakerRegistry.computeIfAbsent(key,
                k -> new LlmCircuitBreaker(k, failureThreshold, openDurationMs, halfOpenMaxProbes, clockMs));
    }

    public List<ProviderEndpoint> resolveEndpoints() {
        if (!dynamicEnvMode) {
            return endpoints;
        }
        List<ProviderEndpoint> list = new ArrayList<>();
        int connectTimeoutMs = AiEnvConfig.getInt("AI_CONNECT_TIMEOUT_MS", "ai.connect.timeout-ms", 6000);
        int readTimeoutMs = AiEnvConfig.getInt("AI_READ_TIMEOUT_MS", "ai.read.timeout-ms", 25000);

        String primaryKey = AiEnvConfig.get("DEEPSEEK_API_KEY", "deepseek.api.key", "");
        String primaryUrl = AiEnvConfig.get("DEEPSEEK_API_BASE_URL", "deepseek.api.base-url", DEFAULT_PRIMARY_URL);
        String primaryModel = AiEnvConfig.get("DEEPSEEK_MODEL", "deepseek.model", DEFAULT_PRIMARY_MODEL);
        String primaryName = AiEnvConfig.get("AI_PRIMARY_PROVIDER_NAME", "ai.primary.provider-name", "deepseek-primary");
        if (primaryKey != null && !primaryKey.trim().isEmpty()) {
            list.add(new ProviderEndpoint(primaryName, primaryUrl, primaryKey, primaryModel, connectTimeoutMs, readTimeoutMs));
        }

        String backupKey = AiEnvConfig.get("AI_BACKUP_API_KEY", "ai.backup.api.key", "");
        String backupUrl = AiEnvConfig.get("AI_BACKUP_API_BASE_URL", "ai.backup.api.base-url", "");
        String backupModel = AiEnvConfig.get("AI_BACKUP_MODEL", "ai.backup.model", primaryModel);
        String backupName = AiEnvConfig.get("AI_BACKUP_PROVIDER_NAME", "ai.backup.provider-name", "openai-compatible-backup");
        if (backupKey != null && !backupKey.trim().isEmpty() && backupUrl != null && !backupUrl.trim().isEmpty()) {
            list.add(new ProviderEndpoint(backupName, backupUrl, backupKey, backupModel, connectTimeoutMs, readTimeoutMs));
        }
        return list;
    }

    @Override
    public boolean isAvailable() {
        return !resolveEndpoints().isEmpty();
    }

    @Override
    public LlmCallResult chat(String systemContent, String userContent) throws IOException {
        return chat(systemContent, userContent, false);
    }

    @Override
    public LlmCallResult chat(String systemContent, String userContent, boolean preferBackup) throws IOException {
        List<ProviderEndpoint> ordered = orderEndpoints(resolveEndpoints(), preferBackup);
        if (ordered.isEmpty()) {
            throw new IllegalStateException("No LLM provider configured");
        }
        IOException lastError = null;
        int shortCircuitedCount = 0;
        for (int i = 0; i < ordered.size(); i++) {
            ProviderEndpoint ep = ordered.get(i);
            boolean isFallback = i > 0 || (preferBackup && ordered.size() > 1);
            LlmCircuitBreaker breaker = circuitBreakerEnabled ? getBreaker(ep.getName()) : null;
            if (breaker != null && !breaker.allowRequest()) {
                shortCircuitedCount++;
                lastError = new IOException("Provider " + ep.getName() + " circuit OPEN (short-circuited)");
                continue;
            }
            try {
                LlmCallResult result = invokeSync(ep, systemContent, userContent, isFallback);
                if (breaker != null) {
                    breaker.recordSuccess();
                }
                return result;
            } catch (IOException ex) {
                if (breaker != null) {
                    breaker.recordFailure();
                }
                lastError = ex;
            } catch (RuntimeException ex) {
                if (breaker != null) {
                    breaker.recordFailure();
                }
                lastError = new IOException(ep.getName() + " runtime failure: " + ex.getMessage(), ex);
            }
        }
        if (shortCircuitedCount == ordered.size()) {
            throw new IOException("All LLM providers circuit OPEN");
        }
        throw lastError == null ? new IOException("All LLM providers failed") : lastError;
    }

    @Override
    public LlmCallResult streamChat(String systemContent, String userContent, Consumer<String> onDelta) throws IOException {
        return streamChat(systemContent, userContent, false, onDelta);
    }

    @Override
    public LlmCallResult streamChat(String systemContent,
                                    String userContent,
                                    boolean preferBackup,
                                    Consumer<String> onDelta) throws IOException {
        List<ProviderEndpoint> ordered = orderEndpoints(resolveEndpoints(), preferBackup);
        if (ordered.isEmpty()) {
            throw new IllegalStateException("No LLM provider configured");
        }
        IOException lastError = null;
        int shortCircuitedCount = 0;
        for (int i = 0; i < ordered.size(); i++) {
            ProviderEndpoint ep = ordered.get(i);
            boolean isFallback = i > 0 || (preferBackup && ordered.size() > 1);
            LlmCircuitBreaker breaker = circuitBreakerEnabled ? getBreaker(ep.getName()) : null;
            if (breaker != null && !breaker.allowRequest()) {
                shortCircuitedCount++;
                lastError = new IOException("Provider " + ep.getName() + " stream circuit OPEN (short-circuited)");
                continue;
            }
            try {
                LlmCallResult result = invokeStream(ep, systemContent, userContent, isFallback, onDelta);
                if (breaker != null) {
                    breaker.recordSuccess();
                }
                return result;
            } catch (IOException ex) {
                if (breaker != null) {
                    breaker.recordFailure();
                }
                lastError = ex;
            } catch (RuntimeException ex) {
                if (breaker != null) {
                    breaker.recordFailure();
                }
                lastError = new IOException(ep.getName() + " stream failure: " + ex.getMessage(), ex);
            }
        }
        if (shortCircuitedCount == ordered.size()) {
            throw new IOException("All streaming LLM providers circuit OPEN");
        }
        throw lastError == null ? new IOException("All streaming LLM providers failed") : lastError;
    }

    private List<ProviderEndpoint> orderEndpoints(List<ProviderEndpoint> active, boolean preferBackup) {
        if (active == null || active.size() <= 1 || !preferBackup) {
            return active == null ? new ArrayList<ProviderEndpoint>() : active;
        }
        List<ProviderEndpoint> reordered = new ArrayList<>(active.size());
        for (int i = 1; i < active.size(); i++) {
            reordered.add(active.get(i));
        }
        reordered.add(active.get(0));
        return reordered;
    }

    private LlmCallResult invokeSync(ProviderEndpoint ep,
                                     String systemContent,
                                     String userContent,
                                     boolean fallbackUsed) throws IOException {
        long start = System.currentTimeMillis();
        HttpURLConnection conn = openJsonPost(ep, systemContent, userContent, false);
        try {
            int status = conn.getResponseCode();
            if (status != 200) {
                String errBody = readAll(conn.getErrorStream());
                throw new IOException("Provider " + ep.getName() + " HTTP " + status + ": " + truncate(errBody, 240));
            }
            String body = readAll(conn.getInputStream());
            int ttftMs = (int) Math.max(0L, System.currentTimeMillis() - start);
            JSONObject root = JSON.parseObject(body);
            if (root == null) {
                throw new IOException("Provider " + ep.getName() + " returned empty JSON");
            }
            JSONArray choices = root.getJSONArray("choices");
            if (choices == null || choices.isEmpty()) {
                throw new IOException("Provider " + ep.getName() + " returned empty choices");
            }
            JSONObject message = choices.getJSONObject(0).getJSONObject("message");
            String content = message == null ? null : message.getString("content");
            if (content == null || content.trim().isEmpty()) {
                throw new IOException("Provider " + ep.getName() + " returned empty content");
            }
            int promptTokens = 0;
            int completionTokens = 0;
            JSONObject usage = root.getJSONObject("usage");
            if (usage != null) {
                promptTokens = usage.getIntValue("prompt_tokens");
                completionTokens = usage.getIntValue("completion_tokens");
            }
            String actualModel = root.getString("model");
            if (actualModel == null || actualModel.trim().isEmpty()) {
                actualModel = ep.getModel();
            }
            return new LlmCallResult(
                    content.trim(),
                    ep.getName(),
                    actualModel,
                    promptTokens,
                    completionTokens,
                    fallbackUsed,
                    ttftMs
            );
        } finally {
            conn.disconnect();
        }
    }

    private LlmCallResult invokeStream(ProviderEndpoint ep,
                                       String systemContent,
                                       String userContent,
                                       boolean fallbackUsed,
                                       Consumer<String> onDelta) throws IOException {
        long start = System.currentTimeMillis();
        HttpURLConnection conn = openJsonPost(ep, systemContent, userContent, true);
        try {
            int status = conn.getResponseCode();
            if (status != 200) {
                String errBody = readAll(conn.getErrorStream());
                throw new IOException("Provider " + ep.getName() + " stream HTTP " + status + ": " + truncate(errBody, 240));
            }
            String contentType = conn.getContentType();
            if (contentType != null && contentType.toLowerCase().contains("application/json")) {
                String body = readAll(conn.getInputStream());
                int ttftMs = (int) Math.max(0L, System.currentTimeMillis() - start);
                JSONObject root = JSON.parseObject(body);
                JSONArray choices = root == null ? null : root.getJSONArray("choices");
                if (choices == null || choices.isEmpty()) {
                    throw new IOException("Provider " + ep.getName() + " returned empty choices");
                }
                String content = choices.getJSONObject(0).getJSONObject("message").getString("content");
                if (content == null) {
                    throw new IOException("Provider " + ep.getName() + " returned empty content");
                }
                if (onDelta != null && !content.isEmpty()) {
                    onDelta.accept(content);
                }
                JSONObject usage = root.getJSONObject("usage");
                int pt = usage == null ? estimateTokens(systemContent, userContent) : usage.getIntValue("prompt_tokens");
                int ct = usage == null ? estimateTokens(content, "") : usage.getIntValue("completion_tokens");
                return new LlmCallResult(content.trim(), ep.getName(), ep.getModel(), pt, ct, fallbackUsed, ttftMs);
            }

            StringBuilder full = new StringBuilder();
            int promptTokens = 0;
            int completionTokens = 0;
            int ttftMs = -1;
            String actualModel = ep.getModel();

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String trimmed = line.trim();
                    if (trimmed.isEmpty() || trimmed.startsWith(":") || !trimmed.startsWith("data:")) {
                        continue;
                    }
                    String data = trimmed.substring(5).trim();
                    if ("[DONE]".equals(data)) {
                        break;
                    }
                    try {
                        JSONObject chunk = JSON.parseObject(data);
                        if (chunk == null) {
                            continue;
                        }
                        if (chunk.getString("model") != null && !chunk.getString("model").trim().isEmpty()) {
                            actualModel = chunk.getString("model").trim();
                        }
                        JSONObject usage = chunk.getJSONObject("usage");
                        if (usage != null) {
                            promptTokens = usage.getIntValue("prompt_tokens");
                            completionTokens = usage.getIntValue("completion_tokens");
                        }
                        JSONArray choices = chunk.getJSONArray("choices");
                        if (choices != null && !choices.isEmpty()) {
                            JSONObject choice0 = choices.getJSONObject(0);
                            JSONObject delta = choice0.getJSONObject("delta");
                            String piece = delta == null ? null : delta.getString("content");
                            if (piece == null) {
                                JSONObject msg = choice0.getJSONObject("message");
                                piece = msg == null ? null : msg.getString("content");
                            }
                            if (piece != null && !piece.isEmpty()) {
                                if (ttftMs < 0) {
                                    ttftMs = (int) Math.max(0L, System.currentTimeMillis() - start);
                                }
                                full.append(piece);
                                if (onDelta != null) {
                                    onDelta.accept(piece);
                                }
                            }
                        }
                    } catch (Exception ignored) {
                    }
                }
            }

            if (full.length() == 0) {
                throw new IOException("Provider " + ep.getName() + " stream ended with empty content");
            }
            if (ttftMs < 0) {
                ttftMs = (int) Math.max(0L, System.currentTimeMillis() - start);
            }
            if (promptTokens <= 0) {
                promptTokens = estimateTokens(systemContent, userContent);
            }
            if (completionTokens <= 0) {
                completionTokens = estimateTokens(full.toString(), "");
            }
            return new LlmCallResult(full.toString().trim(), ep.getName(), actualModel, promptTokens, completionTokens, fallbackUsed, ttftMs);
        } finally {
            conn.disconnect();
        }
    }

    private HttpURLConnection openJsonPost(ProviderEndpoint ep,
                                           String systemContent,
                                           String userContent,
                                           boolean stream) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(ep.getBaseUrl()).openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        conn.setRequestProperty("Authorization", "Bearer " + ep.getApiKey());
        String traceId = TraceIdContext.get();
        if (traceId != null && !traceId.isEmpty()) {
            conn.setRequestProperty(TraceIdContext.HEADER_TRACE_ID, traceId);
        }
        if (stream) {
            conn.setRequestProperty("Accept", "text/event-stream");
        }
        conn.setDoOutput(true);
        conn.setConnectTimeout(ep.getConnectTimeoutMs());
        conn.setReadTimeout(ep.getReadTimeoutMs());

        JSONObject payload = new JSONObject();
        payload.put("model", ep.getModel());
        payload.put("temperature", 0.2);
        if (stream) {
            payload.put("stream", true);
        }
        JSONArray messages = new JSONArray();
        JSONObject sys = new JSONObject();
        sys.put("role", "system");
        sys.put("content", systemContent == null ? "" : systemContent);
        messages.add(sys);
        JSONObject usr = new JSONObject();
        usr.put("role", "user");
        usr.put("content", userContent == null ? "" : userContent);
        messages.add(usr);
        payload.put("messages", messages);

        byte[] bodyBytes = payload.toJSONString().getBytes(StandardCharsets.UTF_8);
        try (OutputStream os = conn.getOutputStream()) {
            os.write(bodyBytes);
            os.flush();
        }
        return conn;
    }

    private String readAll(InputStream stream) throws IOException {
        if (stream == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }

    public static int estimateTokens(String a, String b) {
        int chars = (a == null ? 0 : a.length()) + (b == null ? 0 : b.length());
        return chars <= 0 ? 0 : Math.max(1, (int) Math.ceil(chars * 0.65));
    }

    private String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max);
    }

    public static class ProviderEndpoint {
        private final String name;
        private final String baseUrl;
        private final String apiKey;
        private final String model;
        private final int connectTimeoutMs;
        private final int readTimeoutMs;

        public ProviderEndpoint(String name,
                                String baseUrl,
                                String apiKey,
                                String model,
                                int connectTimeoutMs,
                                int readTimeoutMs) {
            this.name = name;
            this.baseUrl = baseUrl;
            this.apiKey = apiKey;
            this.model = model;
            this.connectTimeoutMs = connectTimeoutMs <= 0 ? 6000 : connectTimeoutMs;
            this.readTimeoutMs = readTimeoutMs <= 0 ? 25000 : readTimeoutMs;
        }

        public String getName() {
            return name;
        }

        public String getBaseUrl() {
            return baseUrl;
        }

        public String getApiKey() {
            return apiKey;
        }

        public String getModel() {
            return model;
        }

        public int getConnectTimeoutMs() {
            return connectTimeoutMs;
        }

        public int getReadTimeoutMs() {
            return readTimeoutMs;
        }
    }
}
