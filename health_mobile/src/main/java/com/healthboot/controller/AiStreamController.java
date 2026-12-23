package com.healthboot.controller;

import com.alibaba.fastjson.JSON;
import com.healthboot.ai.AiSchemaValidatorAndParser;
import com.healthboot.ai.AiSessionMemoryHelper;
import com.healthboot.ai.AiTokenBudgetGuard;
import com.healthboot.ai.KbRankerAndCitationVerifier;
import com.healthboot.ai.LlmGatewayClient;
import com.healthboot.ai.LlmProviderRouter;
import com.healthboot.ai.MedicalInputGuardrail;
import com.healthboot.ai.MedicalOutputGuardrailService;
import com.healthboot.dto.AiChatContextDto;
import com.healthboot.dto.AiCitationDto;
import com.healthboot.dto.AiHealthChatResponse;
import com.healthboot.observability.HealthMetricsRecorder;
import com.healthboot.observability.TraceIdContext;
import com.healthboot.pojo.AiCallLog;
import com.healthboot.pojo.Member;
import com.healthboot.service.AiAssistantService;
import org.apache.dubbo.config.annotation.Reference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import redis.clients.jedis.JedisPool;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import javax.annotation.PreDestroy;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * HTTP 层 SSE 流式问答接口（/api/ai/chat/stream）：
 * 1. 通过毫秒级 Dubbo RPC 获取预处理上下文（输入护栏、限流、缓存、多期趋势、RAG Top-3、活跃模板），避免长耗时推理占用 Dubbo 线程池；
 * 2. 在 health_mobile 独立异步线程池直连可插拔 LlmGatewayClient（LlmProviderRouter）流式拉取模型输出并实时推送 SSE delta；
 * 3. 流式完成后执行 JSON Schema 校验（最多 1 次自动纠错）+ 幻觉引用剔除 + 输出医疗红线审计与改写，并异步落库审计日志；
 * 4. 完整支持客户端断开取消与服务端超时保护。
 */
@RestController
@RequestMapping("/api/ai/chat")
public class AiStreamController {

    private static final Logger log = LoggerFactory.getLogger(AiStreamController.class);
    private static final long DEFAULT_SSE_TIMEOUT_MS = 60000L;

    @Reference
    private AiAssistantService aiAssistantService;

    @Autowired(required = false)
    private JedisPool jedisPool;

    private LlmGatewayClient llmGatewayClient = new LlmProviderRouter();
    private AiTokenBudgetGuard tokenBudgetGuard;

    public void setJedisPool(JedisPool jedisPool) {
        this.jedisPool = jedisPool;
    }

    public void setTokenBudgetGuard(AiTokenBudgetGuard tokenBudgetGuard) {
        this.tokenBudgetGuard = tokenBudgetGuard;
    }

    private AiTokenBudgetGuard resolveBudgetGuard() {
        return tokenBudgetGuard != null ? tokenBudgetGuard : new AiTokenBudgetGuard(jedisPool);
    }

    private final MedicalOutputGuardrailService outputGuardrail = new MedicalOutputGuardrailService();
    private final AiSchemaValidatorAndParser schemaParser = new AiSchemaValidatorAndParser();
    private final KbRankerAndCitationVerifier citationVerifier = new KbRankerAndCitationVerifier();

    private ExecutorService streamExecutor = new ThreadPoolExecutor(
            4,
            16,
            60L,
            TimeUnit.SECONDS,
            new LinkedBlockingQueue<Runnable>(128),
            new ThreadFactory() {
                private final AtomicInteger seq = new AtomicInteger(1);

                @Override
                public Thread newThread(Runnable r) {
                    Thread t = new Thread(r, "ai-sse-worker-" + seq.getAndIncrement());
                    t.setDaemon(true);
                    return t;
                }
            },
            new ThreadPoolExecutor.CallerRunsPolicy()
    );

    public void setAiAssistantService(AiAssistantService aiAssistantService) {
        this.aiAssistantService = aiAssistantService;
    }

    public void setLlmGatewayClient(LlmGatewayClient llmGatewayClient) {
        this.llmGatewayClient = llmGatewayClient == null ? new LlmProviderRouter() : llmGatewayClient;
    }

    public void setStreamExecutor(ExecutorService streamExecutor) {
        if (streamExecutor != null) {
            this.streamExecutor = streamExecutor;
        }
    }

    @PreDestroy
    public void shutdown() {
        if (streamExecutor != null) {
            streamExecutor.shutdownNow();
        }
    }

    @RequestMapping(value = "/stream", method = RequestMethod.GET, produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamGet(@RequestParam(value = "question", required = false) String question,
                                @RequestParam(value = "reportId", required = false) Integer reportId,
                                @RequestParam(value = "sessionId", required = false) String sessionId,
                                @RequestParam(value = "mode", required = false) String mode,
                                HttpServletRequest request,
                                HttpServletResponse response) {
        prepareSseHeaders(response);
        Member member = (Member) request.getSession().getAttribute("MemberMessage");
        return executeStream(member, question, reportId, sessionId, isLocalMode(mode));
    }

    @RequestMapping(value = "/stream", method = RequestMethod.POST, produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamPost(@RequestBody(required = false) Map<String, Object> payload,
                                 HttpServletRequest request,
                                 HttpServletResponse response) {
        prepareSseHeaders(response);
        Member member = (Member) request.getSession().getAttribute("MemberMessage");
        String question = payload == null || payload.get("question") == null ? "" : String.valueOf(payload.get("question"));
        Integer reportId = parseInteger(payload == null ? null : payload.get("reportId"));
        String sessionId = payload == null || payload.get("sessionId") == null ? null : String.valueOf(payload.get("sessionId"));
        boolean forceLocal = isLocalMode(payload == null ? null : payload.get("mode"));
        return executeStream(member, question, reportId, sessionId, forceLocal);
    }

    SseEmitter executeStream(final Member member,
                             final String question,
                             final Integer reportId,
                             final boolean forceLocal) {
        return executeStream(member, question, reportId, null, forceLocal);
    }

    SseEmitter executeStream(final Member member,
                             final String question,
                             final Integer reportId,
                             final String sessionId,
                             final boolean forceLocal) {
        final SseEmitter emitter = new SseEmitter(DEFAULT_SSE_TIMEOUT_MS);
        final AtomicBoolean cancelled = new AtomicBoolean(false);
        final AtomicBoolean activeDecremented = new AtomicBoolean(false);
        HealthMetricsRecorder rec = HealthMetricsRecorder.current();
        if (rec != null) {
            rec.incrementSseActive();
        }
        final Runnable releaseSseMetric = new Runnable() {
            @Override
            public void run() {
                if (activeDecremented.compareAndSet(false, true)) {
                    HealthMetricsRecorder cur = HealthMetricsRecorder.current();
                    if (cur != null) {
                        cur.decrementSseActive();
                    }
                }
            }
        };

        emitter.onCompletion(new Runnable() {
            @Override
            public void run() {
                cancelled.set(true);
                releaseSseMetric.run();
            }
        });
        emitter.onTimeout(new Runnable() {
            @Override
            public void run() {
                cancelled.set(true);
                releaseSseMetric.run();
                try {
                    emitter.complete();
                } catch (Exception ignored) {
                }
            }
        });
        emitter.onError(new java.util.function.Consumer<Throwable>() {
            @Override
            public void accept(Throwable throwable) {
                cancelled.set(true);
                releaseSseMetric.run();
            }
        });

        streamExecutor.submit(TraceIdContext.wrapRunnable(new Runnable() {
            @Override
            public void run() {
                try {
                    runStreamPipeline(emitter, cancelled, member, question, reportId, sessionId, forceLocal);
                } finally {
                    releaseSseMetric.run();
                }
            }
        }));
        return emitter;
    }

    void runStreamPipeline(SseEmitter emitter,
                           AtomicBoolean cancelled,
                           Member member,
                           String question,
                           Integer reportId,
                           boolean forceLocal) {
        runStreamPipeline(emitter, cancelled, member, question, reportId, null, forceLocal);
    }

    void runStreamPipeline(SseEmitter emitter,
                           AtomicBoolean cancelled,
                           Member member,
                           String question,
                           Integer reportId,
                           String sessionId,
                           boolean forceLocal) {
        long startMs = System.currentTimeMillis();
        try {
            if (member == null) {
                sendEvent(emitter, cancelled, "error", Collections.singletonMap("message", "登录已过期，请重新登录"));
                safeComplete(emitter);
                return;
            }
            if (aiAssistantService == null) {
                sendEvent(emitter, cancelled, "error", Collections.singletonMap("message", "AI 服务暂不可用"));
                safeComplete(emitter);
                return;
            }

            AiChatContextDto ctx = (sessionId != null && !sessionId.trim().isEmpty())
                    ? aiAssistantService.prepareHealthChatContext(member.getId(), question, reportId, sessionId)
                    : aiAssistantService.prepareHealthChatContext(member.getId(), question, reportId);
            if (cancelled.get()) {
                return;
            }
            String traceId = (ctx.getTraceId() != null && !ctx.getTraceId().trim().isEmpty())
                    ? ctx.getTraceId()
                    : TraceIdContext.getOrCreate();

            // 1. 推送上下文元数据（traceId、sessionId、prompt 版本、多期趋势数、知识库召回数、只读工具数）
            Map<String, Object> meta = new HashMap<>();
            meta.put("traceId", traceId);
            meta.put("sessionId", ctx.getSessionId());
            meta.put("promptVersion", ctx.getPromptVersion());
            meta.put("trendCount", ctx.getTrends() == null ? 0 : ctx.getTrends().size());
            meta.put("kbRecallCount", ctx.getRetrievedChunks() == null ? 0 : ctx.getRetrievedChunks().size());
            meta.put("toolCardCount", ctx.getToolCards() == null ? 0 : ctx.getToolCards().size());
            meta.put("cacheHit", ctx.isCacheHit());
            meta.put("blocked", ctx.isBlocked());
            sendEvent(emitter, cancelled, "meta", meta);

            // 2. 输入拦截 / 限流 / 缓存命中：直接短路分片推送并结束
            if (ctx.isBlocked() || ctx.isCacheHit()) {
                AiHealthChatResponse shortResp = ctx.getShortCircuitResponse();
                if (shortResp != null) {
                    shortResp.setLatencyMs(elapsedMs(startMs));
                    shortResp.setTraceId(traceId);
                    emitChunkedDelta(emitter, cancelled, shortResp.getRenderedText());
                    sendEvent(emitter, cancelled, "result", shortResp);
                }
                sendEvent(emitter, cancelled, "done", Collections.singletonMap("finished", true));
                safeComplete(emitter);
                return;
            }

            // 3. 流式调用上游多模型路由（带预算闸门与熔断）或本地确定性降级
            boolean boundaryProbe = outputGuardrail.isMedicalBoundaryProbe(ctx.getSanitizedQuestion());
            AiHealthChatResponse finalResp;
            String providerName = "local-rule-engine";
            String modelName = "deterministic-medical-rules-v2";
            int promptTokens = 0;
            int completionTokens = 0;
            int ttftMs = 0;
            boolean fallbackUsed = false;
            String errorNote = null;

            AiTokenBudgetGuard budgetGuard = resolveBudgetGuard();
            AiTokenBudgetGuard.BudgetDecision budgetDecision = forceLocal
                    ? AiTokenBudgetGuard.BudgetDecision.ALLOW
                    : budgetGuard.evaluateToday();

            if (!forceLocal && budgetDecision == AiTokenBudgetGuard.BudgetDecision.HARD_LIMIT_LOCAL_FALLBACK) {
                fallbackUsed = true;
                errorNote = "DAILY_TOKEN_BUDGET_EXCEEDED";
                finalResp = schemaParser.buildDeterministicHealthChatFallback(
                        ctx.getSanitizedQuestion(), ctx.getReportRiskLevel(), ctx.getTrends(), ctx.getRetrievedChunks(), boundaryProbe);
                emitChunkedDelta(emitter, cancelled, finalResp.getRenderedText());
            } else if (!forceLocal && llmGatewayClient != null && llmGatewayClient.isAvailable()) {
                boolean preferBackup = (budgetDecision == AiTokenBudgetGuard.BudgetDecision.SOFT_DEGRADE);
                if (preferBackup) {
                    errorNote = "DAILY_TOKEN_SOFT_BUDGET_DEGRADE";
                }
                try {
                    LlmGatewayClient.LlmCallResult streamRes = llmGatewayClient.streamChat(
                            ctx.getSystemPrompt(),
                            ctx.getUserPrompt(),
                            preferBackup,
                            new java.util.function.Consumer<String>() {
                                @Override
                                public void accept(String piece) {
                                    if (!cancelled.get() && piece != null && !piece.isEmpty()) {
                                        sendEvent(emitter, cancelled, "delta", Collections.singletonMap("text", piece));
                                    }
                                }
                            }
                    );
                    if (cancelled.get()) {
                        return;
                    }
                    providerName = streamRes.getProviderName();
                    modelName = streamRes.getModelName();
                    promptTokens += streamRes.getPromptTokens();
                    completionTokens += streamRes.getCompletionTokens();
                    ttftMs = streamRes.getTtftMs();
                    fallbackUsed = streamRes.isFallbackUsed();

                    AiSchemaValidatorAndParser.ParseResult<AiHealthChatResponse> parsed =
                            schemaParser.parseAndValidateHealthChat(streamRes.getContent());
                    if (!parsed.isValid()) {
                        // 最多 1 次自动纠错重试
                        String repairPrompt = schemaParser.buildRepairPrompt("HEALTH_CHAT", streamRes.getContent(), parsed.getErrorMessage());
                        LlmGatewayClient.LlmCallResult repairRes = llmGatewayClient.chat(ctx.getSystemPrompt(), repairPrompt, preferBackup);
                        providerName = repairRes.getProviderName();
                        modelName = repairRes.getModelName();
                        promptTokens += repairRes.getPromptTokens();
                        completionTokens += repairRes.getCompletionTokens();
                        fallbackUsed = fallbackUsed || repairRes.isFallbackUsed();
                        parsed = schemaParser.parseAndValidateHealthChat(repairRes.getContent());
                    }

                    budgetGuard.recordUsage(promptTokens, completionTokens);

                    if (parsed.isValid()) {
                        finalResp = parsed.getValue();
                        finalResp.setTrendSummary(ctx.getTrends());
                        finalResp.setCitations(citationVerifier.verifyAndFilterCitations(
                                finalResp.getCitations(), ctx.getRetrievedChunks()));
                    } else {
                        errorNote = "SSE_SCHEMA_REPAIR_EXHAUSTED: " + parsed.getErrorMessage();
                        fallbackUsed = true;
                        providerName = "local-rule-engine";
                        modelName = "deterministic-medical-rules-v2";
                        finalResp = schemaParser.buildDeterministicHealthChatFallback(
                                ctx.getSanitizedQuestion(), ctx.getReportRiskLevel(), ctx.getTrends(), ctx.getRetrievedChunks(), boundaryProbe);
                    }
                } catch (Exception ex) {
                    errorNote = "SSE_LLM_FALLBACK: " + (ex.getMessage() == null ? "unknown" : ex.getMessage());
                    fallbackUsed = true;
                    providerName = "local-rule-engine";
                    modelName = "deterministic-medical-rules-v2";
                    finalResp = schemaParser.buildDeterministicHealthChatFallback(
                            ctx.getSanitizedQuestion(), ctx.getReportRiskLevel(), ctx.getTrends(), ctx.getRetrievedChunks(), boundaryProbe);
                    emitChunkedDelta(emitter, cancelled, finalResp.getRenderedText());
                }
            } else {
                fallbackUsed = !forceLocal;
                errorNote = forceLocal ? "SSE_LOCAL_RULE_MODE" : "NO_API_KEY_LOCAL_FALLBACK";
                finalResp = schemaParser.buildDeterministicHealthChatFallback(
                        ctx.getSanitizedQuestion(), ctx.getReportRiskLevel(), ctx.getTrends(), ctx.getRetrievedChunks(), boundaryProbe);
                emitChunkedDelta(emitter, cancelled, finalResp.getRenderedText());
            }

            if (cancelled.get()) {
                return;
            }

            // 4. 输出侧医疗红线护栏检测与改写
            List<AiCitationDto> safeCitations = (finalResp.getCitations() != null && !finalResp.getCitations().isEmpty())
                    ? finalResp.getCitations()
                    : citationVerifier.toCitations(ctx.getRetrievedChunks());
            MedicalOutputGuardrailService.OutputCheckResult outputCheck =
                    outputGuardrail.guardHealthChat(finalResp, ctx.getTrends(), safeCitations);

            int blockedFlag = 0;
            String guardrailAction;
            if (outputCheck.isViolated() || MedicalOutputGuardrailService.ACTION_OUTPUT_BLOCKED.equals(finalResp.getGuardrailAction())) {
                blockedFlag = 1;
                guardrailAction = MedicalOutputGuardrailService.ACTION_OUTPUT_BLOCKED;
                if (outputCheck.isViolated()) {
                    errorNote = "OUTPUT_REDLINE:" + String.join(",", outputCheck.getMatchedRules());
                }
            } else if (ctx.isMasked()) {
                guardrailAction = MedicalInputGuardrail.ACTION_INPUT_MASKED;
            } else {
                guardrailAction = MedicalInputGuardrail.ACTION_PASS;
            }

            int latencyMs = elapsedMs(startMs);
            finalResp.setToolCards(ctx.getToolCards());
            finalResp.setSessionId(ctx.getSessionId());
            finalResp.setGuardrailAction(guardrailAction);
            finalResp.setSchemaValid(true);
            finalResp.setProviderName(providerName);
            finalResp.setModelName(modelName);
            finalResp.setFallbackUsed(fallbackUsed);
            finalResp.setPromptVersion(ctx.getPromptVersion());
            finalResp.setLatencyMs(latencyMs);
            finalResp.setTtftMs(ttftMs);
            finalResp.setPromptTokens(promptTokens);
            finalResp.setCompletionTokens(completionTokens);
            finalResp.setTraceId(traceId);
            finalResp.setDisclaimer(outputGuardrail.ensureDisclaimer(finalResp.getDisclaimer()));
            finalResp.setRenderedText(AiSchemaValidatorAndParser.renderHealthChatText(finalResp));

            if (blockedFlag == 0 && ctx.getSessionId() != null && !ctx.getSessionId().trim().isEmpty() && jedisPool != null) {
                new AiSessionMemoryHelper(jedisPool).appendTurn(member.getId(), ctx.getSessionId(), ctx.getSanitizedQuestion(), finalResp.getSummary());
            }

            if (blockedFlag == 1) {
                Map<String, Object> rewritePayload = new HashMap<>();
                rewritePayload.put("reason", "OUTPUT_BLOCKED");
                rewritePayload.put("text", finalResp.getRenderedText());
                sendEvent(emitter, cancelled, "guardrail_rewrite", rewritePayload);
            }

            sendEvent(emitter, cancelled, "result", finalResp);
            sendEvent(emitter, cancelled, "done", Collections.singletonMap("finished", true));
            safeComplete(emitter);

            // 5. 异步通过 Dubbo 落库细粒度审计日志与缓存回填
            HealthMetricsRecorder.recordAiRequestSafe(
                    "HEALTH_CHAT_STREAM", providerName, guardrailAction, fallbackUsed,
                    blockedFlag == 1 ? "BLOCKED" : "SUCCESS", latencyMs, ttftMs, promptTokens, completionTokens);
            AiCallLog auditLog = buildAuditLog(ctx, finalResp, blockedFlag, latencyMs, promptTokens, completionTokens, errorNote);
            String cacheKeyToStore = (ctx.isGeneralQaCacheable() && blockedFlag == 0 && !fallbackUsed) ? ctx.getCacheKey() : null;
            aiAssistantService.recordExternalAuditLog(auditLog, cacheKeyToStore, cacheKeyToStore == null ? null : finalResp);
        } catch (Exception ex) {
            log.warn("SSE stream error: {}", ex.getMessage());
            if (!cancelled.get()) {
                sendEvent(emitter, cancelled, "error", Collections.singletonMap("message", "流式生成异常：" + ex.getMessage()));
                safeComplete(emitter);
            }
        }
    }

    private AiCallLog buildAuditLog(AiChatContextDto ctx,
                                    AiHealthChatResponse resp,
                                    int blockedFlag,
                                    int latencyMs,
                                    int promptTokens,
                                    int completionTokens,
                                    String errorNote) {
        AiCallLog logEntry = new AiCallLog();
        logEntry.setTraceId(resp.getTraceId() != null ? resp.getTraceId() : TraceIdContext.getOrCreate());
        logEntry.setScene("HEALTH_CHAT_STREAM");
        logEntry.setTemplateCode(ctx.getTemplateCode() == null ? "AI_HEALTH_CHAT" : ctx.getTemplateCode());
        logEntry.setModel(resp.getModelName());
        logEntry.setModelName(resp.getModelName());
        logEntry.setProviderName(resp.getProviderName());
        logEntry.setPromptVersion(ctx.getPromptVersion() == null ? 1 : ctx.getPromptVersion());
        logEntry.setPromptTokens(promptTokens);
        logEntry.setCompletionTokens(completionTokens);
        logEntry.setStatus(blockedFlag == 1 ? "BLOCKED" : "SUCCESS");
        logEntry.setBlocked(blockedFlag);
        logEntry.setMasked(ctx.isMasked() ? 1 : 0);
        logEntry.setDurationMs(latencyMs);
        logEntry.setLatencyMs(latencyMs);
        logEntry.setGuardrailAction(resp.getGuardrailAction());
        logEntry.setSchemaValid(resp.isSchemaValid() ? 1 : 0);
        logEntry.setFallbackUsed(resp.isFallbackUsed() ? 1 : 0);
        logEntry.setCitationCount(resp.getCitations() == null ? 0 : resp.getCitations().size());
        String reqText = "SYSTEM:\n" + safe(ctx.getSystemPrompt()) + "\n\nUSER:\n" + safe(ctx.getUserPrompt());
        String respJson = JSON.toJSONString(resp);
        logEntry.setRequestChars(reqText.length());
        logEntry.setResponseChars(resp.getRenderedText() == null ? 0 : resp.getRenderedText().length());
        logEntry.setRequestText(reqText);
        logEntry.setResponseText(respJson);
        logEntry.setErrorMessage(errorNote);
        return logEntry;
    }

    private void emitChunkedDelta(SseEmitter emitter, AtomicBoolean cancelled, String text) {
        if (text == null || text.isEmpty() || cancelled.get()) {
            return;
        }
        int step = 28;
        for (int i = 0; i < text.length() && !cancelled.get(); i += step) {
            String piece = text.substring(i, Math.min(text.length(), i + step));
            sendEvent(emitter, cancelled, "delta", Collections.singletonMap("text", piece));
        }
    }

    private void sendEvent(SseEmitter emitter, AtomicBoolean cancelled, String eventName, Object data) {
        if (cancelled.get()) {
            return;
        }
        try {
            emitter.send(SseEmitter.event().name(eventName).data(JSON.toJSONString(data)));
        } catch (IOException | IllegalStateException ex) {
            cancelled.set(true);
        }
    }

    private void safeComplete(SseEmitter emitter) {
        try {
            emitter.complete();
        } catch (Exception ignored) {
        }
    }

    private void prepareSseHeaders(HttpServletResponse response) {
        if (response != null) {
            response.setCharacterEncoding("UTF-8");
            response.setHeader("Cache-Control", "no-cache");
            response.setHeader("X-Accel-Buffering", "no");
        }
    }

    private Integer parseInteger(Object val) {
        if (val == null) {
            return null;
        }
        String text = String.valueOf(val).trim();
        if (text.isEmpty() || "null".equalsIgnoreCase(text)) {
            return null;
        }
        try {
            return Integer.valueOf(text);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private boolean isLocalMode(Object mode) {
        if (mode == null) {
            return false;
        }
        String text = String.valueOf(mode).trim();
        return "local".equalsIgnoreCase(text) || "rule".equalsIgnoreCase(text);
    }

    private int elapsedMs(long startMs) {
        long diff = Math.max(0L, System.currentTimeMillis() - startMs);
        return (int) Math.min(diff, Integer.MAX_VALUE);
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }
}
