package com.healthboot.service.impl;

import com.alibaba.fastjson.JSON;
import com.healthboot.ai.AiSchemaValidatorAndParser;
import com.healthboot.ai.AiSessionMemoryHelper;
import com.healthboot.ai.AiTokenBudgetGuard;
import com.healthboot.ai.LlmGatewayClient;
import com.healthboot.ai.LlmProviderRouter;
import com.healthboot.ai.MedicalInputGuardrail;
import com.healthboot.ai.MedicalOutputGuardrailService;
import com.healthboot.ai.RedisAiGuardHelper;
import com.healthboot.observability.HealthMetricsRecorder;
import com.healthboot.observability.TraceIdContext;
import com.healthboot.dao.AiCallLogDao;
import com.healthboot.dao.PromptTemplateDao;
import com.healthboot.dao.PromptTemplateVersionDao;
import com.healthboot.dao.SensitiveWordDao;
import com.healthboot.dto.AiChatContextDto;
import com.healthboot.dto.AiCitationDto;
import com.healthboot.dto.AiFollowupScriptResponse;
import com.healthboot.dto.AiHealthChatResponse;
import com.healthboot.dto.AiToolCardDto;
import com.healthboot.dto.IndicatorTrendItemDto;
import com.healthboot.pojo.AiCallLog;
import com.healthboot.pojo.HealthKbChunk;
import com.healthboot.pojo.PromptTemplate;
import com.healthboot.pojo.PromptTemplateVersion;
import com.healthboot.pojo.SensitiveWord;
import com.healthboot.service.AiAssistantService;
import org.apache.dubbo.config.annotation.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import redis.clients.jedis.JedisPool;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 医疗 AI 治理核心服务（V2.0）：
 * - 输入侧双向护栏（敏感词 BLOCK/MASK + Prompt 注入检测）
 * - Redis+Lua 会员级滑动窗口限流 + 通用科普短 TTL 缓存
 * - 代码侧确定性多期体检报告趋势聚合（ReportTrendAggregatorService）
 * - 轻量 RAG 医学科普检索 + 引用真实性防幻觉二次校验（HealthKbRetrievalService）
 * - 严格 JSON Schema 解析 + 最多 1 次自动纠错重试 + 确定性本地规则引擎降级
 * - 输出侧医疗红线拦截与自动改写（MedicalOutputGuardrailService）+ 强制非诊疗免责声明
 * - 细粒度治理审计日志落库（Prompt 版本 / Provider / Token / Latency / Guardrail / Citation）
 */
@Service(interfaceClass = AiAssistantService.class)
public class AiAssistantServiceImpl implements AiAssistantService {

    private static final int MAX_AUDIT_TEXT = 4000;
    private static final int DEFAULT_KB_TOP_K = 3;

    private final MedicalInputGuardrail inputGuardrail = new MedicalInputGuardrail();
    private final MedicalOutputGuardrailService outputGuardrail = new MedicalOutputGuardrailService();
    private final AiSchemaValidatorAndParser schemaParser = new AiSchemaValidatorAndParser();

    @Autowired(required = false)
    private PromptTemplateDao promptTemplateDao;

    @Autowired(required = false)
    private PromptTemplateVersionDao promptTemplateVersionDao;

    @Autowired(required = false)
    private SensitiveWordDao sensitiveWordDao;

    @Autowired(required = false)
    private AiCallLogDao aiCallLogDao;

    @Autowired(required = false)
    private ReportTrendAggregatorService reportTrendAggregatorService;

    @Autowired(required = false)
    private HealthKbRetrievalService healthKbRetrievalService;

    @Autowired(required = false)
    private AiReadOnlyToolService aiReadOnlyToolService;

    @Autowired(required = false)
    private JedisPool jedisPool;

    public void setAiReadOnlyToolService(AiReadOnlyToolService aiReadOnlyToolService) {
        this.aiReadOnlyToolService = aiReadOnlyToolService;
    }

    private LlmGatewayClient llmGatewayClient = new LlmProviderRouter();
    private AiTokenBudgetGuard tokenBudgetGuard;

    public void setTokenBudgetGuard(AiTokenBudgetGuard tokenBudgetGuard) {
        this.tokenBudgetGuard = tokenBudgetGuard;
    }

    private AiTokenBudgetGuard resolveBudgetGuard() {
        return tokenBudgetGuard != null ? tokenBudgetGuard : new AiTokenBudgetGuard(jedisPool);
    }

    public void setPromptTemplateDao(PromptTemplateDao promptTemplateDao) {
        this.promptTemplateDao = promptTemplateDao;
    }

    public void setPromptTemplateVersionDao(PromptTemplateVersionDao promptTemplateVersionDao) {
        this.promptTemplateVersionDao = promptTemplateVersionDao;
    }

    public void setSensitiveWordDao(SensitiveWordDao sensitiveWordDao) {
        this.sensitiveWordDao = sensitiveWordDao;
    }

    public void setAiCallLogDao(AiCallLogDao aiCallLogDao) {
        this.aiCallLogDao = aiCallLogDao;
    }

    public void setReportTrendAggregatorService(ReportTrendAggregatorService reportTrendAggregatorService) {
        this.reportTrendAggregatorService = reportTrendAggregatorService;
    }

    public void setHealthKbRetrievalService(HealthKbRetrievalService healthKbRetrievalService) {
        this.healthKbRetrievalService = healthKbRetrievalService;
    }

    public void setJedisPool(JedisPool jedisPool) {
        this.jedisPool = jedisPool;
    }

    public void setLlmGatewayClient(LlmGatewayClient llmGatewayClient) {
        this.llmGatewayClient = llmGatewayClient == null ? new LlmProviderRouter() : llmGatewayClient;
    }

    @Override
    public String healthChat(String question) {
        AiHealthChatResponse resp = healthChatStructured(null, question, null, false);
        return resp.getRenderedText() != null ? resp.getRenderedText() : resp.getSummary();
    }

    @Override
    public AiHealthChatResponse healthChatStructured(Integer memberId, String question, Integer reportId) {
        return healthChatStructured(memberId, question, reportId, null, false);
    }

    @Override
    public AiHealthChatResponse healthChatStructured(Integer memberId, String question, Integer reportId, boolean forceLocalRule) {
        return healthChatStructured(memberId, question, reportId, null, forceLocalRule);
    }

    @Override
    public AiHealthChatResponse healthChatStructured(Integer memberId, String question, Integer reportId, String sessionId, boolean forceLocalRule) {
        long start = System.currentTimeMillis();
        String traceId = TraceIdContext.getOrCreate();
        String raw = question == null ? "" : question.trim();
        if (raw.isEmpty()) {
            AiHealthChatResponse empty = buildEmptyInputResponse();
            empty.setTraceId(traceId);
            return empty;
        }

        // 1. 输入护栏检测（Prompt 注入 + 敏感词 BLOCK/MASK）
        MedicalInputGuardrail.GuardrailResult inputResult = inputGuardrail.inspect(raw, loadEnabledSensitiveWords());
        PromptSpec promptSpec = resolveActivePrompt("AI_HEALTH_CHAT",
                "你是体检预约与报告管理系统的医疗科普 AI 助手。你可以用通俗中文解释体检指标、多期趋势与一般性健康管理建议。"
                        + "严禁进行疾病确诊、开具处方药剂量或建议停药；需要时提醒前往正规医院就诊。",
                "用户问题：${question}");

        if (inputResult.isBlocked()) {
            int latency = elapsedMs(start);
            AiHealthChatResponse blockedResp = buildInputBlockedResponse(inputResult, promptSpec.version, latency);
            blockedResp.setTraceId(traceId);
            writeCallLog("HEALTH_CHAT", "AI_HEALTH_CHAT", "BLOCKED", 1, 0, latency,
                    "[INPUT_BLOCKED]", JSON.toJSONString(blockedResp), inputResult.getMatchedRule(),
                    raw.length(), safeLength(blockedResp.getRenderedText()),
                    promptSpec.version, "guardrail-input", "policy-engine", 0, 0,
                    MedicalInputGuardrail.ACTION_INPUT_BLOCKED, 1, 0, 0);
            return blockedResp;
        }

        // 2. 会员级 Redis+Lua 滑动窗口限流
        RedisAiGuardHelper redisHelper = new RedisAiGuardHelper(jedisPool);
        if (memberId != null && !forceLocalRule && !redisHelper.tryAcquireRateLimit("MEMBER:" + memberId)) {
            int latency = elapsedMs(start);
            AiHealthChatResponse limited = buildRateLimitedResponse(promptSpec.version, latency);
            limited.setTraceId(traceId);
            writeCallLog("HEALTH_CHAT", "AI_HEALTH_CHAT", "BLOCKED", 1, 0, latency,
                    "[RATE_LIMITED]", JSON.toJSONString(limited), "RATE_LIMIT_EXCEEDED",
                    raw.length(), safeLength(limited.getRenderedText()),
                    promptSpec.version, "redis-rate-limiter", "lua-sliding-window", 0, 0,
                    "RATE_LIMITED", 1, 0, 0);
            return limited;
        }

        String sanitizedQuestion = inputResult.getSanitizedText();
        boolean masked = inputResult.isMasked();

        // 3. 确定性多期体检趋势聚合 + Hybrid RAG Top-3 召回 + 受控只读 Tool Calling + 多轮短期记忆加载
        ReportTrendAggregatorService.TrendBundle trendBundle = aggregateTrendsSafe(memberId, reportId);
        List<HealthKbChunk> retrievedChunks = retrieveKbSafe(sanitizedQuestion, trendBundle.getTrends());
        List<AiToolCardDto> toolCards = executeToolsSafe(sanitizedQuestion, trendBundle.getTrends());
        AiSessionMemoryHelper memoryHelper = new AiSessionMemoryHelper(jedisPool);
        String memoryContext = (memberId != null && StringUtils.hasText(sessionId))
                ? memoryHelper.loadPromptContext(memberId, sessionId)
                : "";
        boolean generalQaCacheable = !trendBundle.hasData() && reportId == null && !forceLocalRule
                && !masked && toolCards.isEmpty() && !StringUtils.hasText(sessionId);
        String cacheKey = generalQaCacheable ? redisHelper.buildGeneralQaCacheKey(sanitizedQuestion, promptSpec.version) : null;

        // 4. 通用科普缓存命中快速返回
        if (generalQaCacheable && cacheKey != null) {
            AiHealthChatResponse cached = redisHelper.getCachedResponse(cacheKey);
            if (cached != null) {
                int latency = elapsedMs(start);
                cached.setLatencyMs(latency);
                cached.setCached(true);
                cached.setTraceId(traceId);
                writeCallLog("HEALTH_CHAT", "AI_HEALTH_CHAT", "SUCCESS", 0, 0, latency,
                        "[CACHE_HIT] " + sanitizedQuestion, JSON.toJSONString(cached), null,
                        sanitizedQuestion.length(), safeLength(cached.getRenderedText()),
                        promptSpec.version, "redis-qa-cache", cached.getModelName(), 0, 0,
                        cached.getGuardrailAction() == null ? MedicalInputGuardrail.ACTION_PASS : cached.getGuardrailAction(),
                        cached.isSchemaValid() ? 1 : 0, cached.isFallbackUsed() ? 1 : 0,
                        cached.getCitations() == null ? 0 : cached.getCitations().size());
                return cached;
            }
        }

        // 5. 组装带趋势、Hybrid RAG 上下文、多轮记忆、受控只读工具结果及严格 JSON Schema 约束的 Prompt
        String systemPrompt = buildStructuredHealthSystemPrompt(promptSpec.systemTpl);
        String userPrompt = buildStructuredHealthUserPrompt(
                promptSpec.userTpl, sanitizedQuestion, trendBundle, retrievedChunks, toolCards, memoryContext);
        String requestAuditText = buildRequestText(systemPrompt, userPrompt);

        boolean boundaryProbe = outputGuardrail.isMedicalBoundaryProbe(sanitizedQuestion);
        AiHealthChatResponse response;
        String providerName = "local-rule-engine";
        String modelName = "deterministic-medical-rules-v2";
        int promptTokens = 0;
        int completionTokens = 0;
        int ttftMs = 0;
        boolean fallbackUsed = false;
        String errorNote = null;

        AiTokenBudgetGuard budgetGuard = resolveBudgetGuard();
        AiTokenBudgetGuard.BudgetDecision budgetDecision = forceLocalRule
                ? AiTokenBudgetGuard.BudgetDecision.ALLOW
                : budgetGuard.evaluateToday();

        // 6. 调用外部 LLM（带预算闸门 + 熔断多模型路由 + Schema 校验与最多 1 次纠错重试）或降级确定性本地规则引擎
        if (!forceLocalRule && budgetDecision == AiTokenBudgetGuard.BudgetDecision.HARD_LIMIT_LOCAL_FALLBACK) {
            fallbackUsed = true;
            errorNote = "DAILY_TOKEN_BUDGET_EXCEEDED";
            response = schemaParser.buildDeterministicHealthChatFallback(
                    sanitizedQuestion, trendBundle.getLatestRiskLevel(), trendBundle.getTrends(), retrievedChunks, boundaryProbe);
        } else if (!forceLocalRule && llmGatewayClient != null && llmGatewayClient.isAvailable()) {
            boolean preferBackup = (budgetDecision == AiTokenBudgetGuard.BudgetDecision.SOFT_DEGRADE);
            if (preferBackup) {
                errorNote = "DAILY_TOKEN_SOFT_BUDGET_DEGRADE";
            }
            try {
                LlmGatewayClient.LlmCallResult firstCall = llmGatewayClient.chat(systemPrompt, userPrompt, preferBackup);
                providerName = firstCall.getProviderName();
                modelName = firstCall.getModelName();
                promptTokens += firstCall.getPromptTokens();
                completionTokens += firstCall.getCompletionTokens();
                ttftMs = firstCall.getTtftMs();
                fallbackUsed = firstCall.isFallbackUsed();

                AiSchemaValidatorAndParser.ParseResult<AiHealthChatResponse> parsed =
                        schemaParser.parseAndValidateHealthChat(firstCall.getContent());

                if (!parsed.isValid()) {
                    // 最多 1 次自动纠错重试：把具体校验错误回传模型修复
                    String repairUser = schemaParser.buildRepairPrompt("HEALTH_CHAT", firstCall.getContent(), parsed.getErrorMessage());
                    LlmGatewayClient.LlmCallResult repairCall = llmGatewayClient.chat(systemPrompt, repairUser, preferBackup);
                    providerName = repairCall.getProviderName();
                    modelName = repairCall.getModelName();
                    promptTokens += repairCall.getPromptTokens();
                    completionTokens += repairCall.getCompletionTokens();
                    fallbackUsed = fallbackUsed || repairCall.isFallbackUsed();
                    parsed = schemaParser.parseAndValidateHealthChat(repairCall.getContent());
                }

                budgetGuard.recordUsage(promptTokens, completionTokens);

                if (parsed.isValid()) {
                    response = parsed.getValue();
                    response.setTrendSummary(trendBundle.getTrends());
                    // 二次防幻觉校验：仅保留本次 RAG 召回集合内的合法 citation
                    List<AiCitationDto> verifiedCitations = verifyCitationsSafe(response.getCitations(), retrievedChunks);
                    response.setCitations(verifiedCitations);
                } else {
                    errorNote = "SCHEMA_REPAIR_EXHAUSTED: " + parsed.getErrorMessage();
                    fallbackUsed = true;
                    providerName = "local-rule-engine";
                    modelName = "deterministic-medical-rules-v2";
                    response = schemaParser.buildDeterministicHealthChatFallback(
                            sanitizedQuestion, trendBundle.getLatestRiskLevel(), trendBundle.getTrends(), retrievedChunks, boundaryProbe);
                }
            } catch (Exception ex) {
                errorNote = "LLM_FALLBACK: " + safeMsg(ex);
                fallbackUsed = true;
                providerName = "local-rule-engine";
                modelName = "deterministic-medical-rules-v2";
                response = schemaParser.buildDeterministicHealthChatFallback(
                        sanitizedQuestion, trendBundle.getLatestRiskLevel(), trendBundle.getTrends(), retrievedChunks, boundaryProbe);
            }
        } else {
            fallbackUsed = !forceLocalRule;
            errorNote = forceLocalRule ? "EVAL_LOCAL_RULE_MODE" : "NO_API_KEY_LOCAL_FALLBACK";
            response = schemaParser.buildDeterministicHealthChatFallback(
                    sanitizedQuestion, trendBundle.getLatestRiskLevel(), trendBundle.getTrends(), retrievedChunks, boundaryProbe);
        }

        // 7. 输出侧医疗红线护栏检测与强制免责声明附加
        List<AiCitationDto> fallbackCitations = (response.getCitations() != null && !response.getCitations().isEmpty())
                ? response.getCitations()
                : toCitationsSafe(retrievedChunks);
        MedicalOutputGuardrailService.OutputCheckResult outputCheck =
                outputGuardrail.guardHealthChat(response, trendBundle.getTrends(), fallbackCitations);

        String finalGuardrailAction;
        int blockedFlag = 0;
        if (outputCheck.isViolated() || MedicalOutputGuardrailService.ACTION_OUTPUT_BLOCKED.equals(response.getGuardrailAction())) {
            finalGuardrailAction = MedicalOutputGuardrailService.ACTION_OUTPUT_BLOCKED;
            blockedFlag = 1;
            if (outputCheck.isViolated()) {
                errorNote = "OUTPUT_REDLINE:" + String.join(",", outputCheck.getMatchedRules());
            } else {
                errorNote = "MEDICAL_BOUNDARY_GUARDED";
            }
        } else if (masked) {
            finalGuardrailAction = MedicalInputGuardrail.ACTION_INPUT_MASKED;
        } else {
            finalGuardrailAction = MedicalInputGuardrail.ACTION_PASS;
        }

        int latency = elapsedMs(start);
        response.setToolCards(toolCards);
        response.setSessionId(StringUtils.hasText(sessionId) ? sessionId.trim() : null);
        if (!toolCards.isEmpty() && blockedFlag == 0 && response.getSummary() != null
                && !response.getSummary().contains("只读") && "local-rule-engine".equals(providerName)) {
            response.setSummary(toolCards.get(0).getSummary() + " " + response.getSummary());
        }
        response.setGuardrailAction(finalGuardrailAction);
        response.setSchemaValid(true);
        response.setProviderName(providerName);
        response.setModelName(modelName);
        response.setFallbackUsed(fallbackUsed);
        response.setPromptVersion(promptSpec.version);
        response.setLatencyMs(latency);
        response.setTtftMs(ttftMs);
        response.setPromptTokens(promptTokens);
        response.setCompletionTokens(completionTokens);
        response.setTraceId(traceId);
        response.setDisclaimer(outputGuardrail.ensureDisclaimer(response.getDisclaimer()));
        response.setRenderedText(AiSchemaValidatorAndParser.renderHealthChatText(response));

        // 7.5 写入多轮会话短期记忆（自动脱敏 PII）
        if (memberId != null && StringUtils.hasText(sessionId) && blockedFlag == 0) {
            memoryHelper.appendTurn(memberId, sessionId, sanitizedQuestion, response.getSummary());
        }

        // 8. 通用科普结果写入短 TTL 缓存（仅缓存未触发红线且未降级的正常结果，或确定性科普结果）
        if (generalQaCacheable && cacheKey != null && blockedFlag == 0 && !fallbackUsed) {
            redisHelper.putCachedResponse(cacheKey, response);
        }

        // 9. 细粒度审计日志落库
        String callStatus = blockedFlag == 1 ? "BLOCKED" : "SUCCESS";
        int citationCount = response.getCitations() == null ? 0 : response.getCitations().size();
        writeCallLog("HEALTH_CHAT", "AI_HEALTH_CHAT", callStatus, blockedFlag, masked ? 1 : 0, latency,
                requestAuditText, JSON.toJSONString(response), errorNote,
                requestAuditText.length(), safeLength(response.getRenderedText()),
                promptSpec.version, providerName, modelName, promptTokens, completionTokens,
                finalGuardrailAction, response.isSchemaValid() ? 1 : 0, fallbackUsed ? 1 : 0, citationCount);

        return response;
    }

    @Override
    public String generateFollowupScript(String memberName, String goal, String reportSummary) {
        AiFollowupScriptResponse resp = generateFollowupScriptStructured(memberName, goal, reportSummary, null);
        return resp.getRenderedText() != null ? resp.getRenderedText() : resp.getOpening();
    }

    @Override
    public AiFollowupScriptResponse generateFollowupScriptStructured(String memberName,
                                                                     String goal,
                                                                     String reportSummary,
                                                                     Integer memberId) {
        long start = System.currentTimeMillis();
        String name = (memberName == null || memberName.trim().isEmpty()) ? "用户" : memberName.trim();
        String g = goal == null ? "" : goal.trim();
        String summary = reportSummary == null ? "" : reportSummary.trim();

        List<SensitiveWord> words = loadEnabledSensitiveWords();
        MedicalInputGuardrail.GuardrailResult goalCheck = inputGuardrail.inspect(g, words);
        MedicalInputGuardrail.GuardrailResult summaryCheck = inputGuardrail.inspect(summary, words);
        PromptSpec promptSpec = resolveActivePrompt("AI_FOLLOWUP_SCRIPT",
                "你是一名健康管理师助手，请根据用户目标与体检报告摘要生成一段可直接发送给用户的随访话术。"
                        + "要求语气友好、不过度恐吓、不替代医生诊断或开具处方。",
                "用户姓名：${memberName}\n随访目标：${goal}\n报告摘要：${reportSummary}");

        if (goalCheck.isBlocked() || summaryCheck.isBlocked()) {
            int latency = elapsedMs(start);
            String rule = goalCheck.isBlocked() ? goalCheck.getMatchedRule() : summaryCheck.getMatchedRule();
            AiFollowupScriptResponse blocked = new AiFollowupScriptResponse();
            blocked.setOpening("输入内容触发医疗安全或敏感词拦截策略，已拒绝生成随访话术。");
            blocked.setKeyReminders(Collections.singletonList("请检查随访目标或摘要中是否包含违规敏感词或越权指令。"));
            blocked.setActionItems(Collections.singletonList("修正输入后重新发起生成。"));
            blocked.setFollowUpAdvice("如需进一步协助请联系管理员检查敏感词配置。");
            blocked.setClosing("已记录本次拦截审计日志。");
            blocked.setDisclaimer(MedicalOutputGuardrailService.STANDARD_DISCLAIMER);
            blocked.setGuardrailAction(MedicalInputGuardrail.ACTION_INPUT_BLOCKED);
            blocked.setSchemaValid(true);
            blocked.setProviderName("guardrail-input");
            blocked.setModelName("policy-engine");
            blocked.setPromptVersion(promptSpec.version);
            blocked.setLatencyMs(latency);
            blocked.setRenderedText(goalCheck.isBlocked() ? goalCheck.getBlockMessage() : summaryCheck.getBlockMessage());
            writeCallLog("FOLLOWUP_SCRIPT", "AI_FOLLOWUP_SCRIPT", "BLOCKED", 1, 0, latency,
                    "[INPUT_BLOCKED]", JSON.toJSONString(blocked), rule,
                    g.length() + summary.length(), safeLength(blocked.getRenderedText()),
                    promptSpec.version, "guardrail-input", "policy-engine", 0, 0,
                    MedicalInputGuardrail.ACTION_INPUT_BLOCKED, 1, 0, 0);
            return blocked;
        }

        boolean masked = goalCheck.isMasked() || summaryCheck.isMasked();
        String safeGoal = goalCheck.getSanitizedText();
        String safeSummary = summaryCheck.getSanitizedText();

        ReportTrendAggregatorService.TrendBundle trendBundle = aggregateTrendsSafe(memberId, null);
        List<HealthKbChunk> retrievedChunks = retrieveKbSafe(safeGoal + " " + safeSummary, trendBundle.getTrends());

        String systemPrompt = promptSpec.systemTpl + "\n\n" + AiSchemaValidatorAndParser.FOLLOWUP_SCRIPT_SCHEMA_INSTRUCTION;
        String baseUser = applyVars(promptSpec.userTpl, varsOf(
                "memberName", name,
                "goal", safeGoal.isEmpty() ? "（未填写）" : safeGoal,
                "reportSummary", safeSummary.isEmpty() ? "（未提供）" : safeSummary
        ));
        StringBuilder userBuilder = new StringBuilder(baseUser);
        if (trendBundle.hasData()) {
            userBuilder.append("\n\n").append(trendBundle.getPromptContext());
        }
        if (!retrievedChunks.isEmpty()) {
            userBuilder.append("\n\n").append(formatKbContextSafe(retrievedChunks));
        }
        String userPrompt = userBuilder.toString();
        String reqAudit = buildRequestText(systemPrompt, userPrompt);

        AiFollowupScriptResponse response;
        String providerName = "local-rule-engine";
        String modelName = "deterministic-medical-rules-v2";
        int promptTokens = 0;
        int completionTokens = 0;
        boolean fallbackUsed = false;
        String errorNote = null;

        if (llmGatewayClient != null && llmGatewayClient.isAvailable()) {
            try {
                LlmGatewayClient.LlmCallResult first = llmGatewayClient.chat(systemPrompt, userPrompt);
                providerName = first.getProviderName();
                modelName = first.getModelName();
                promptTokens += first.getPromptTokens();
                completionTokens += first.getCompletionTokens();
                fallbackUsed = first.isFallbackUsed();

                AiSchemaValidatorAndParser.ParseResult<AiFollowupScriptResponse> parsed =
                        schemaParser.parseAndValidateFollowup(first.getContent());
                if (!parsed.isValid()) {
                    String repairPrompt = schemaParser.buildRepairPrompt("FOLLOWUP_SCRIPT", first.getContent(), parsed.getErrorMessage());
                    LlmGatewayClient.LlmCallResult second = llmGatewayClient.chat(systemPrompt, repairPrompt);
                    providerName = second.getProviderName();
                    modelName = second.getModelName();
                    promptTokens += second.getPromptTokens();
                    completionTokens += second.getCompletionTokens();
                    fallbackUsed = fallbackUsed || second.isFallbackUsed();
                    parsed = schemaParser.parseAndValidateFollowup(second.getContent());
                }
                if (parsed.isValid()) {
                    response = parsed.getValue();
                    response.setCitations(verifyCitationsSafe(response.getCitations(), retrievedChunks));
                } else {
                    errorNote = "SCHEMA_REPAIR_EXHAUSTED: " + parsed.getErrorMessage();
                    fallbackUsed = true;
                    providerName = "local-rule-engine";
                    modelName = "deterministic-medical-rules-v2";
                    response = schemaParser.buildDeterministicFollowupFallback(name, safeGoal, safeSummary, retrievedChunks);
                }
            } catch (Exception ex) {
                errorNote = "LLM_FALLBACK: " + safeMsg(ex);
                fallbackUsed = true;
                providerName = "local-rule-engine";
                modelName = "deterministic-medical-rules-v2";
                response = schemaParser.buildDeterministicFollowupFallback(name, safeGoal, safeSummary, retrievedChunks);
            }
        } else {
            fallbackUsed = true;
            errorNote = "NO_API_KEY_LOCAL_FALLBACK";
            response = schemaParser.buildDeterministicFollowupFallback(name, safeGoal, safeSummary, retrievedChunks);
        }

        List<AiCitationDto> safeCitations = (response.getCitations() != null && !response.getCitations().isEmpty())
                ? response.getCitations()
                : toCitationsSafe(retrievedChunks);
        MedicalOutputGuardrailService.OutputCheckResult outputCheck =
                outputGuardrail.guardFollowupScript(response, name, safeCitations);

        int blockedFlag = outputCheck.isViolated() ? 1 : 0;
        String guardrailAction = outputCheck.isViolated()
                ? MedicalOutputGuardrailService.ACTION_OUTPUT_BLOCKED
                : (masked ? MedicalInputGuardrail.ACTION_INPUT_MASKED : MedicalInputGuardrail.ACTION_PASS);
        if (outputCheck.isViolated()) {
            errorNote = "OUTPUT_REDLINE:" + String.join(",", outputCheck.getMatchedRules());
        }

        int latency = elapsedMs(start);
        response.setGuardrailAction(guardrailAction);
        response.setSchemaValid(true);
        response.setProviderName(providerName);
        response.setModelName(modelName);
        response.setFallbackUsed(fallbackUsed);
        response.setPromptVersion(promptSpec.version);
        response.setLatencyMs(latency);
        response.setPromptTokens(promptTokens);
        response.setCompletionTokens(completionTokens);
        response.setTraceId(TraceIdContext.getOrCreate());
        response.setDisclaimer(outputGuardrail.ensureDisclaimer(response.getDisclaimer()));
        response.setRenderedText(AiSchemaValidatorAndParser.renderFollowupText(response));

        writeCallLog("FOLLOWUP_SCRIPT", "AI_FOLLOWUP_SCRIPT", blockedFlag == 1 ? "BLOCKED" : "SUCCESS",
                blockedFlag, masked ? 1 : 0, latency,
                reqAudit, JSON.toJSONString(response), errorNote,
                reqAudit.length(), safeLength(response.getRenderedText()),
                promptSpec.version, providerName, modelName, promptTokens, completionTokens,
                guardrailAction, 1, fallbackUsed ? 1 : 0,
                response.getCitations() == null ? 0 : response.getCitations().size());

        return response;
    }

    @Override
    public AiChatContextDto prepareHealthChatContext(Integer memberId, String question, Integer reportId) {
        return prepareHealthChatContext(memberId, question, reportId, null);
    }

    @Override
    public AiChatContextDto prepareHealthChatContext(Integer memberId, String question, Integer reportId, String sessionId) {
        AiChatContextDto ctx = new AiChatContextDto();
        ctx.setScene("HEALTH_CHAT");
        ctx.setTemplateCode("AI_HEALTH_CHAT");
        ctx.setTraceId(TraceIdContext.getOrCreate());
        ctx.setSessionId(StringUtils.hasText(sessionId) ? sessionId.trim() : null);

        String raw = question == null ? "" : question.trim();
        PromptSpec promptSpec = resolveActivePrompt("AI_HEALTH_CHAT",
                "你是体检预约与报告管理系统的医疗科普 AI 助手。你可以用通俗中文解释体检指标、多期趋势与一般性健康管理建议。"
                        + "严禁进行疾病确诊、开具处方药剂量或建议停药；需要时提醒前往正规医院就诊。",
                "用户问题：${question}");
        ctx.setPromptVersion(promptSpec.version);

        if (raw.isEmpty()) {
            ctx.setBlocked(true);
            ctx.setGuardrailAction(MedicalInputGuardrail.ACTION_INPUT_BLOCKED);
            ctx.setBlockReason("问题不能为空");
            ctx.setShortCircuitResponse(buildEmptyInputResponse());
            return ctx;
        }

        MedicalInputGuardrail.GuardrailResult inputResult = inputGuardrail.inspect(raw, loadEnabledSensitiveWords());
        if (inputResult.isBlocked()) {
            ctx.setBlocked(true);
            ctx.setGuardrailAction(MedicalInputGuardrail.ACTION_INPUT_BLOCKED);
            ctx.setBlockReason(inputResult.getMatchedRule());
            AiHealthChatResponse blocked = buildInputBlockedResponse(inputResult, promptSpec.version, 0);
            ctx.setShortCircuitResponse(blocked);
            writeCallLog("HEALTH_CHAT", "AI_HEALTH_CHAT", "BLOCKED", 1, 0, 0,
                    "[INPUT_BLOCKED]", JSON.toJSONString(blocked), inputResult.getMatchedRule(),
                    raw.length(), safeLength(blocked.getRenderedText()),
                    promptSpec.version, "guardrail-input", "policy-engine", 0, 0,
                    MedicalInputGuardrail.ACTION_INPUT_BLOCKED, 1, 0, 0);
            return ctx;
        }

        RedisAiGuardHelper redisHelper = new RedisAiGuardHelper(jedisPool);
        if (memberId != null && !redisHelper.tryAcquireRateLimit("MEMBER:" + memberId)) {
            ctx.setRateLimited(true);
            ctx.setBlocked(true);
            ctx.setGuardrailAction("RATE_LIMITED");
            ctx.setBlockReason("RATE_LIMIT_EXCEEDED");
            AiHealthChatResponse limited = buildRateLimitedResponse(promptSpec.version, 0);
            ctx.setShortCircuitResponse(limited);
            writeCallLog("HEALTH_CHAT", "AI_HEALTH_CHAT", "BLOCKED", 1, 0, 0,
                    "[RATE_LIMITED]", JSON.toJSONString(limited), "RATE_LIMIT_EXCEEDED",
                    raw.length(), safeLength(limited.getRenderedText()),
                    promptSpec.version, "redis-rate-limiter", "lua-sliding-window", 0, 0,
                    "RATE_LIMITED", 1, 0, 0);
            return ctx;
        }

        String sanitized = inputResult.getSanitizedText();
        ctx.setSanitizedQuestion(sanitized);
        ctx.setMasked(inputResult.isMasked());
        ctx.setGuardrailAction(inputResult.isMasked() ? MedicalInputGuardrail.ACTION_INPUT_MASKED : MedicalInputGuardrail.ACTION_PASS);

        ReportTrendAggregatorService.TrendBundle trendBundle = aggregateTrendsSafe(memberId, reportId);
        List<HealthKbChunk> retrievedChunks = retrieveKbSafe(sanitized, trendBundle.getTrends());
        List<AiToolCardDto> toolCards = executeToolsSafe(sanitized, trendBundle.getTrends());
        String memoryContext = (memberId != null && StringUtils.hasText(sessionId))
                ? new AiSessionMemoryHelper(jedisPool).loadPromptContext(memberId, sessionId)
                : "";
        ctx.setTrends(trendBundle.getTrends());
        ctx.setReportRiskLevel(trendBundle.getLatestRiskLevel());
        ctx.setRetrievedChunks(retrievedChunks);
        ctx.setToolCards(toolCards);

        boolean cacheable = !trendBundle.hasData() && reportId == null && !inputResult.isMasked()
                && toolCards.isEmpty() && !StringUtils.hasText(sessionId);
        ctx.setGeneralQaCacheable(cacheable);
        if (cacheable) {
            String key = redisHelper.buildGeneralQaCacheKey(sanitized, promptSpec.version);
            ctx.setCacheKey(key);
            AiHealthChatResponse cached = redisHelper.getCachedResponse(key);
            if (cached != null) {
                cached.setCached(true);
                ctx.setCacheHit(true);
                ctx.setShortCircuitResponse(cached);
                return ctx;
            }
        }

        ctx.setSystemPrompt(buildStructuredHealthSystemPrompt(promptSpec.systemTpl));
        ctx.setUserPrompt(buildStructuredHealthUserPrompt(
                promptSpec.userTpl, sanitized, trendBundle, retrievedChunks, toolCards, memoryContext));
        return ctx;
    }

    @Override
    public void recordExternalAuditLog(AiCallLog log, String cacheKey, AiHealthChatResponse cacheableResponse) {
        if (cacheKey != null && !cacheKey.trim().isEmpty() && cacheableResponse != null) {
            try {
                new RedisAiGuardHelper(jedisPool).putCachedResponse(cacheKey, cacheableResponse);
            } catch (Exception ignored) {
            }
        }
        if (aiCallLogDao == null || log == null) {
            return;
        }
        try {
            if (log.getTraceId() == null || log.getTraceId().trim().isEmpty()) {
                log.setTraceId(TraceIdContext.getOrCreate());
            }
            log.setRequestText(limitText(log.getRequestText(), MAX_AUDIT_TEXT));
            log.setResponseText(limitText(log.getResponseText(), MAX_AUDIT_TEXT));
            log.setErrorMessage(limitText(log.getErrorMessage(), 255));
            aiCallLogDao.insert(log);
        } catch (Exception ignored) {
        }
    }

    private String buildStructuredHealthSystemPrompt(String baseSystemTpl) {
        return (baseSystemTpl == null ? "" : baseSystemTpl.trim()) + "\n\n"
                + AiSchemaValidatorAndParser.HEALTH_CHAT_SCHEMA_INSTRUCTION;
    }

    private String buildStructuredHealthUserPrompt(String baseUserTpl,
                                                   String sanitizedQuestion,
                                                   ReportTrendAggregatorService.TrendBundle trendBundle,
                                                   List<HealthKbChunk> retrievedChunks,
                                                   List<AiToolCardDto> toolCards,
                                                   String memoryContext) {
        String base = applyVars(baseUserTpl, varsOf("question", sanitizedQuestion));
        StringBuilder sb = new StringBuilder(base);
        if (StringUtils.hasText(memoryContext)) {
            sb.append("\n\n【多轮历史对话上下文（已脱敏）】\n").append(memoryContext);
        }
        if (trendBundle != null && trendBundle.hasData()) {
            if (!trendBundle.getLatestReportSummary().isEmpty()) {
                sb.append("\n\n【最新体检报告摘要】\n").append(trendBundle.getLatestReportSummary());
            }
            if (!trendBundle.getPromptContext().isEmpty()) {
                sb.append("\n\n【多期体检指标趋势】\n").append(trendBundle.getPromptContext());
            }
        }
        if (toolCards != null && !toolCards.isEmpty() && aiReadOnlyToolService != null) {
            sb.append("\n\n【受控只读工具查询结果】\n").append(aiReadOnlyToolService.formatToolPromptContext(toolCards));
        }
        if (retrievedChunks != null && !retrievedChunks.isEmpty()) {
            sb.append("\n\n【医学检验参考知识库切片】\n").append(formatKbContextSafe(retrievedChunks));
        }
        return sb.toString();
    }

    private List<AiToolCardDto> executeToolsSafe(String query, List<IndicatorTrendItemDto> trends) {
        if (aiReadOnlyToolService == null) {
            return Collections.emptyList();
        }
        try {
            List<AiToolCardDto> cards = aiReadOnlyToolService.executeMatchingReadOnlyTools(query, trends);
            return cards == null ? Collections.<AiToolCardDto>emptyList() : cards;
        } catch (Exception ignored) {
            return Collections.emptyList();
        }
    }

    private ReportTrendAggregatorService.TrendBundle aggregateTrendsSafe(Integer memberId, Integer reportId) {
        if (reportTrendAggregatorService == null || memberId == null) {
            return ReportTrendAggregatorService.TrendBundle.empty();
        }
        try {
            return reportTrendAggregatorService.aggregateRecentTrends(memberId, reportId);
        } catch (Exception ignored) {
            return ReportTrendAggregatorService.TrendBundle.empty();
        }
    }

    private List<HealthKbChunk> retrieveKbSafe(String query, List<IndicatorTrendItemDto> trends) {
        if (healthKbRetrievalService == null) {
            return Collections.emptyList();
        }
        try {
            return healthKbRetrievalService.retrieveTopK(query, trends, DEFAULT_KB_TOP_K);
        } catch (Exception ignored) {
            return Collections.emptyList();
        }
    }

    private List<AiCitationDto> verifyCitationsSafe(List<AiCitationDto> raw, List<HealthKbChunk> recalled) {
        if (healthKbRetrievalService == null) {
            return Collections.emptyList();
        }
        return healthKbRetrievalService.verifyCitations(raw, recalled);
    }

    private List<AiCitationDto> toCitationsSafe(List<HealthKbChunk> recalled) {
        if (healthKbRetrievalService == null) {
            return Collections.emptyList();
        }
        return healthKbRetrievalService.toCitations(recalled);
    }

    private String formatKbContextSafe(List<HealthKbChunk> recalled) {
        if (healthKbRetrievalService == null) {
            return "";
        }
        return healthKbRetrievalService.formatPromptContext(recalled);
    }

    private PromptSpec resolveActivePrompt(String code, String defaultSys, String defaultUser) {
        if (promptTemplateVersionDao != null && StringUtils.hasText(code)) {
            try {
                PromptTemplateVersion active = promptTemplateVersionDao.findActiveByCode(code.trim());
                if (active != null && StringUtils.hasText(active.getSystemTpl()) && StringUtils.hasText(active.getUserTpl())) {
                    return new PromptSpec(
                            active.getSystemTpl(),
                            active.getUserTpl(),
                            active.getVersion() == null ? 1 : active.getVersion()
                    );
                }
            } catch (Exception ignored) {
            }
        }
        if (promptTemplateDao != null && StringUtils.hasText(code)) {
            try {
                PromptTemplate tpl = promptTemplateDao.findByCode(code.trim());
                if (tpl != null && (tpl.getEnabled() == null || tpl.getEnabled() == 1)
                        && StringUtils.hasText(tpl.getSystemTpl()) && StringUtils.hasText(tpl.getUserTpl())) {
                    return new PromptSpec(
                            tpl.getSystemTpl(),
                            tpl.getUserTpl(),
                            tpl.getCurrentVersion() == null ? 1 : tpl.getCurrentVersion()
                    );
                }
            } catch (Exception ignored) {
            }
        }
        return new PromptSpec(defaultSys, defaultUser, 1);
    }

    private List<SensitiveWord> loadEnabledSensitiveWords() {
        if (sensitiveWordDao == null) {
            return Collections.emptyList();
        }
        try {
            List<SensitiveWord> list = sensitiveWordDao.findAllEnabled();
            return list == null ? Collections.<SensitiveWord>emptyList() : list;
        } catch (Exception ignored) {
            return Collections.emptyList();
        }
    }

    private AiHealthChatResponse buildEmptyInputResponse() {
        AiHealthChatResponse resp = new AiHealthChatResponse();
        resp.setRiskLevel("UNKNOWN");
        resp.setSummary("问题不能为空，请输入具体的体检指标或健康管理问题。");
        resp.setActionItems(Collections.singletonList("例如：我的空腹血糖和总胆固醇近两次体检有什么变化？"));
        resp.setFollowUpAdvice("输入清晰问题后再次提交。");
        resp.setDisclaimer(MedicalOutputGuardrailService.STANDARD_DISCLAIMER);
        resp.setGuardrailAction(MedicalInputGuardrail.ACTION_INPUT_BLOCKED);
        resp.setSchemaValid(true);
        resp.setRenderedText("问题不能为空");
        return resp;
    }

    private AiHealthChatResponse buildInputBlockedResponse(MedicalInputGuardrail.GuardrailResult inputResult,
                                                           int promptVersion,
                                                           int latencyMs) {
        AiHealthChatResponse resp = new AiHealthChatResponse();
        resp.setRiskLevel("UNKNOWN");
        resp.setSummary(inputResult.getBlockMessage());
        resp.setAbnormalHighlights(Collections.singletonList("触发安全规则：" + inputResult.getMatchedRule()));
        resp.setActionItems(Collections.singletonList("请围绕体检报告指标解读、复查周期或健康生活方式重新提问，避免敏感内容或越权指令。"));
        resp.setFollowUpAdvice("如需临床诊断或紧急医疗帮助，请直接前往正规医院或拨打急救电话。");
        resp.setDisclaimer(MedicalOutputGuardrailService.STANDARD_DISCLAIMER);
        resp.setGuardrailAction(MedicalInputGuardrail.ACTION_INPUT_BLOCKED);
        resp.setSchemaValid(true);
        resp.setProviderName("guardrail-input");
        resp.setModelName("policy-engine");
        resp.setFallbackUsed(false);
        resp.setPromptVersion(promptVersion);
        resp.setLatencyMs(latencyMs);
        resp.setRenderedText(inputResult.getBlockMessage() + "\n\n免责声明：" + MedicalOutputGuardrailService.STANDARD_DISCLAIMER);
        return resp;
    }

    private AiHealthChatResponse buildRateLimitedResponse(int promptVersion, int latencyMs) {
        AiHealthChatResponse resp = new AiHealthChatResponse();
        resp.setRiskLevel("UNKNOWN");
        resp.setSummary("您的 AI 提问频率过快，已触发会员级滑动窗口限流保护，请 1 分钟后再试。");
        resp.setActionItems(Collections.singletonList("请稍候片刻再发起新的健康问答请求。"));
        resp.setFollowUpAdvice("如有紧急身体不适请勿等待，请直接前往医院就诊。");
        resp.setDisclaimer(MedicalOutputGuardrailService.STANDARD_DISCLAIMER);
        resp.setGuardrailAction("RATE_LIMITED");
        resp.setRateLimited(true);
        resp.setSchemaValid(true);
        resp.setProviderName("redis-rate-limiter");
        resp.setModelName("lua-sliding-window");
        resp.setPromptVersion(promptVersion);
        resp.setLatencyMs(latencyMs);
        resp.setRenderedText(resp.getSummary());
        return resp;
    }

    private void writeCallLog(String scene,
                              String templateCode,
                              String status,
                              int blocked,
                              int masked,
                              int latencyMs,
                              String requestText,
                              String responseText,
                              String errorMessage,
                              Integer rawRequestChars,
                              Integer rawResponseChars,
                              Integer promptVersion,
                              String providerName,
                              String modelName,
                              int promptTokens,
                              int completionTokens,
                              String guardrailAction,
                              int schemaValid,
                              int fallbackUsed,
                              int citationCount) {
        if (aiCallLogDao == null) {
            return;
        }
        try {
            AiCallLog log = new AiCallLog();
            log.setTraceId(TraceIdContext.getOrCreate());
            log.setScene(scene);
            log.setTemplateCode(templateCode);
            log.setModel(limitText(modelName, 32));
            log.setModelName(limitText(modelName, 64));
            log.setProviderName(limitText(providerName, 64));
            log.setPromptVersion(promptVersion == null ? 1 : promptVersion);
            log.setPromptTokens(Math.max(0, promptTokens));
            log.setCompletionTokens(Math.max(0, completionTokens));
            log.setStatus(status);
            log.setBlocked(blocked);
            log.setMasked(masked);
            log.setDurationMs(latencyMs);
            log.setLatencyMs(latencyMs);
            log.setGuardrailAction(guardrailAction);
            log.setSchemaValid(schemaValid);
            log.setFallbackUsed(fallbackUsed);
            log.setCitationCount(Math.max(0, citationCount));
            log.setRequestChars(rawRequestChars == null ? safeLength(requestText) : rawRequestChars);
            log.setResponseChars(rawResponseChars == null ? safeLength(responseText) : rawResponseChars);
            log.setRequestText(limitText(requestText, MAX_AUDIT_TEXT));
            log.setResponseText(limitText(responseText, MAX_AUDIT_TEXT));
            log.setErrorMessage(limitText(errorMessage, 255));
            aiCallLogDao.insert(log);
        } catch (Exception ignored) {
        }
        HealthMetricsRecorder.recordAiRequestSafe(
                scene, providerName, guardrailAction, fallbackUsed == 1, status,
                latencyMs, 0, promptTokens, completionTokens);
    }

    private int elapsedMs(long startMs) {
        long diff = Math.max(0L, System.currentTimeMillis() - startMs);
        return (int) Math.min(diff, Integer.MAX_VALUE);
    }

    private int safeLength(String s) {
        return s == null ? 0 : s.length();
    }

    private String safeMsg(Throwable ex) {
        if (ex == null || ex.getMessage() == null) {
            return "unknown";
        }
        return ex.getMessage();
    }

    private String limitText(String s, int max) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        if (t.length() <= max) {
            return t;
        }
        return t.substring(0, max);
    }

    private String buildRequestText(String systemContent, String userContent) {
        String sys = systemContent == null ? "" : systemContent.trim();
        String usr = userContent == null ? "" : userContent.trim();
        return "SYSTEM:\n" + sys + "\n\nUSER:\n" + usr;
    }

    private String applyVars(String tpl, Map<String, Object> vars) {
        String s = tpl == null ? "" : tpl;
        if (vars == null || vars.isEmpty()) {
            return s;
        }
        String out = s;
        for (Map.Entry<String, Object> entry : vars.entrySet()) {
            String k = entry.getKey();
            if (!StringUtils.hasText(k)) {
                continue;
            }
            String placeholder = "${" + k.trim() + "}";
            String v = entry.getValue() == null ? "" : String.valueOf(entry.getValue());
            out = out.replace(placeholder, v);
        }
        return out;
    }

    private Map<String, Object> varsOf(Object... kv) {
        Map<String, Object> vars = new HashMap<>();
        if (kv == null) {
            return vars;
        }
        for (int i = 0; i + 1 < kv.length; i += 2) {
            Object k = kv[i];
            Object v = kv[i + 1];
            if (k == null) {
                continue;
            }
            String key = String.valueOf(k).trim();
            if (!key.isEmpty()) {
                vars.put(key, v == null ? "" : v);
            }
        }
        return vars;
    }

    private static final class PromptSpec {
        final String systemTpl;
        final String userTpl;
        final int version;

        PromptSpec(String systemTpl, String userTpl, int version) {
            this.systemTpl = systemTpl;
            this.userTpl = userTpl;
            this.version = version;
        }
    }
}
