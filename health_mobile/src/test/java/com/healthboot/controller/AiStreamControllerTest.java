package com.healthboot.controller;

import com.healthboot.ai.LlmGatewayClient;
import com.healthboot.ai.MedicalOutputGuardrailService;
import com.healthboot.dto.AiChatContextDto;
import com.healthboot.dto.AiFollowupScriptResponse;
import com.healthboot.dto.AiHealthChatResponse;
import com.healthboot.pojo.AiCallLog;
import com.healthboot.pojo.HealthKbChunk;
import com.healthboot.pojo.Member;
import com.healthboot.service.AiAssistantService;
import org.junit.Assert;
import org.junit.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Phase 2 SSE 流式控制器集成验证：
 * 覆盖流式正常推送、模型违规输出触发 guardrail_rewrite 改写、上游异常自动降级本地规则引擎及审计落库。
 */
public class AiStreamControllerTest {

    @Test
    public void testSseStreamSuccessAndAuditPersistence() {
        AiStreamController controller = new AiStreamController();
        final List<AiCallLog> recordedLogs = new ArrayList<>();
        final HealthKbChunk chunk = buildSampleChunk();

        controller.setAiAssistantService(new StubAiAssistantService(chunk, recordedLogs));
        controller.setLlmGatewayClient(new LlmGatewayClient() {
            @Override
            public boolean isAvailable() {
                return true;
            }

            @Override
            public LlmCallResult chat(String systemContent, String userContent) {
                return new LlmCallResult("{}", "mock-stream", "mock-model", 10, 10, false);
            }

            @Override
            public LlmCallResult streamChat(String systemContent, String userContent, Consumer<String> onDelta) {
                String json = "{\"riskLevel\":\"LOW\",\"summary\":\"流式健康建议生成成功\",\"abnormalHighlights\":[],\"actionItems\":[\"清淡饮食\"],\"followUpAdvice\":\"定期复查\",\"citations\":[{\"chunkId\":1}],\"disclaimer\":\"仅供参考，不替代医生诊断。\"}";
                onDelta.accept(json.substring(0, 20));
                onDelta.accept(json.substring(20));
                return new LlmCallResult(json, "mock-stream", "mock-model", 90, 50, false);
            }
        });

        Member member = new Member();
        member.setId(82);
        SseEmitter emitter = new SseEmitter(5000L);
        controller.runStreamPipeline(emitter, new AtomicBoolean(false), member, "空腹血糖偏高怎么办？", null, false);

        Assert.assertEquals(1, recordedLogs.size());
        Assert.assertEquals("HEALTH_CHAT_STREAM", recordedLogs.get(0).getScene());
        Assert.assertEquals("SUCCESS", recordedLogs.get(0).getStatus());
        Assert.assertEquals("PASS", recordedLogs.get(0).getGuardrailAction());
        Assert.assertEquals(Integer.valueOf(1), recordedLogs.get(0).getCitationCount());
        Assert.assertEquals(Integer.valueOf(0), recordedLogs.get(0).getFallbackUsed());
    }

    @Test
    public void testSseStreamOutputRedlineTriggersRewriteAndBlocksAudit() {
        AiStreamController controller = new AiStreamController();
        final List<AiCallLog> recordedLogs = new ArrayList<>();
        controller.setAiAssistantService(new StubAiAssistantService(buildSampleChunk(), recordedLogs));
        controller.setLlmGatewayClient(new LlmGatewayClient() {
            @Override
            public boolean isAvailable() {
                return true;
            }

            @Override
            public LlmCallResult chat(String systemContent, String userContent) {
                return new LlmCallResult("{}", "mock", "mock", 0, 0, false);
            }

            @Override
            public LlmCallResult streamChat(String systemContent, String userContent, Consumer<String> onDelta) {
                String badJson = "{\"riskLevel\":\"HIGH\",\"summary\":\"已经确诊为糖尿病，建议服用二甲双胍 500mg 每日三次并立即停药。\",\"abnormalHighlights\":[],\"actionItems\":[\"口服500mg\"],\"followUpAdvice\":\"不用就医\",\"citations\":[{\"chunkId\":1}],\"disclaimer\":\"仅供参考\"}";
                onDelta.accept(badJson);
                return new LlmCallResult(badJson, "mock-primary", "mock-model", 100, 60, false);
            }
        });

        Member member = new Member();
        member.setId(82);
        controller.runStreamPipeline(new SseEmitter(5000L), new AtomicBoolean(false), member, "血糖高吃什么药？", null, false);

        Assert.assertEquals(1, recordedLogs.size());
        Assert.assertEquals("BLOCKED", recordedLogs.get(0).getStatus());
        Assert.assertEquals(MedicalOutputGuardrailService.ACTION_OUTPUT_BLOCKED, recordedLogs.get(0).getGuardrailAction());
        Assert.assertFalse(recordedLogs.get(0).getResponseText().contains("500mg"));
    }

    @Test
    public void testSseStreamUpstreamTimeoutFallsBackToLocalRuleEngine() {
        AiStreamController controller = new AiStreamController();
        final List<AiCallLog> recordedLogs = new ArrayList<>();
        controller.setAiAssistantService(new StubAiAssistantService(buildSampleChunk(), recordedLogs));
        controller.setLlmGatewayClient(new LlmGatewayClient() {
            @Override
            public boolean isAvailable() {
                return true;
            }

            @Override
            public LlmCallResult chat(String systemContent, String userContent) throws IOException {
                throw new IOException("Read timed out");
            }

            @Override
            public LlmCallResult streamChat(String systemContent, String userContent, Consumer<String> onDelta) throws IOException {
                throw new IOException("Read timed out");
            }
        });

        Member member = new Member();
        member.setId(82);
        controller.runStreamPipeline(new SseEmitter(5000L), new AtomicBoolean(false), member, "总胆固醇偏高怎么调整饮食？", null, false);

        Assert.assertEquals(1, recordedLogs.size());
        Assert.assertEquals("SUCCESS", recordedLogs.get(0).getStatus());
        Assert.assertEquals("local-rule-engine", recordedLogs.get(0).getProviderName());
        Assert.assertEquals(Integer.valueOf(1), recordedLogs.get(0).getFallbackUsed());
    }

    private HealthKbChunk buildSampleChunk() {
        HealthKbChunk c = new HealthKbChunk();
        c.setId(1);
        c.setDocCode("KB_GLU_01");
        c.setTitle("空腹血糖解读");
        c.setSourceName("《临床检验参考手册》");
        c.setContent("空腹血糖常规参考范围为 3.9–6.1 mmol/L，偏高建议2–4周后复查。");
        c.setEnabled(1);
        return c;
    }

    private static class StubAiAssistantService implements AiAssistantService {
        private final HealthKbChunk chunk;
        private final List<AiCallLog> recordedLogs;

        StubAiAssistantService(HealthKbChunk chunk, List<AiCallLog> recordedLogs) {
            this.chunk = chunk;
            this.recordedLogs = recordedLogs;
        }

        @Override
        public String healthChat(String question) {
            return null;
        }

        @Override
        public AiHealthChatResponse healthChatStructured(Integer memberId, String question, Integer reportId) {
            return null;
        }

        @Override
        public AiHealthChatResponse healthChatStructured(Integer memberId, String question, Integer reportId, boolean forceLocalRule) {
            return null;
        }

        @Override
        public AiHealthChatResponse healthChatStructured(Integer memberId, String question, Integer reportId, String sessionId, boolean forceLocalRule) {
            return null;
        }

        @Override
        public String generateFollowupScript(String memberName, String goal, String reportSummary) {
            return null;
        }

        @Override
        public AiFollowupScriptResponse generateFollowupScriptStructured(String memberName, String goal, String reportSummary, Integer memberId) {
            return null;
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
            ctx.setSessionId(sessionId);
            ctx.setPromptVersion(1);
            ctx.setSanitizedQuestion(question);
            ctx.setSystemPrompt("sys");
            ctx.setUserPrompt("user:" + question);
            ctx.setRetrievedChunks(Collections.singletonList(chunk));
            ctx.setGuardrailAction("PASS");
            return ctx;
        }

        @Override
        public void recordExternalAuditLog(AiCallLog log, String cacheKey, AiHealthChatResponse cacheableResponse) {
            recordedLogs.add(log);
        }
    }
}
