package com.healthboot.observability;

import com.healthboot.ai.LlmCircuitBreaker;
import com.healthboot.ai.LlmProviderRouter;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.After;
import org.junit.Assert;
import org.junit.Test;

/**
 * Phase V3-3 Micrometer 可观测指标采集单测：
 * 验证所有 AI 治理、TTFT、熔断状态、SSE 并发、预约防重/防超卖、库存对账漂移与 Outbox 事件指标均准确注册并计数。
 */
public class HealthMetricsRecorderTest {

    @After
    public void tearDown() {
        HealthMetricsRecorder.bindForTest(null);
        LlmProviderRouter.getGlobalBreakers().remove("test-obs-provider");
    }

    @Test
    public void testAllCustomMetricsRegisteredAndIncremented() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        LlmCircuitBreaker cb = new LlmCircuitBreaker("test-obs-provider", 2, 10000L, 1, System::currentTimeMillis);
        LlmProviderRouter.getGlobalBreakers().put("test-obs-provider", cb);

        HealthMetricsRecorder recorder = new HealthMetricsRecorder(registry);
        recorder.incrementSseActive();
        recorder.incrementSseActive();
        recorder.decrementSseActive();

        recorder.recordAiRequest("HEALTH_CHAT_STREAM", "test-obs-provider", "PASS", false, "SUCCESS", 420, 115, 320, 180);
        recorder.recordBookingSubmit("mobile", "success");
        recorder.recordBookingSubmit("mobile", "sold_out");
        recorder.recordBookingSubmit("mobile", "idempotency_reject");
        recorder.recordStockReconcileDrift("REDIS_DRIFT", true);
        recorder.recordOutboxEvent("ORDER_CREATED", "recorded");
        recorder.recordOutboxEvent("ORDER_CREATED", "sent");

        // 触发熔断 OPEN -> Gauge 值应实时变为 2.0
        cb.recordFailure();
        cb.recordFailure();

        Assert.assertEquals(1.0, registry.get("sse_active_connections").gauge().value(), 0.001);
        Assert.assertEquals(2.0, registry.get("ai_circuit_breaker_state").tag("provider", "test-obs-provider").gauge().value(), 0.001);
        Assert.assertEquals(1.0, registry.get("ai_requests_total")
                .tag("scene", "HEALTH_CHAT_STREAM")
                .tag("provider", "test-obs-provider")
                .tag("guardrail_action", "PASS")
                .counter().count(), 0.001);
        Assert.assertEquals(320.0, registry.get("ai_tokens_total").tag("type", "prompt").counter().count(), 0.001);
        Assert.assertEquals(180.0, registry.get("ai_tokens_total").tag("type", "completion").counter().count(), 0.001);
        Assert.assertEquals(1L, registry.get("ai_llm_ttft_seconds").tag("provider", "test-obs-provider").timer().count());
        Assert.assertEquals(1L, registry.get("ai_chat_latency_seconds").tag("scene", "HEALTH_CHAT_STREAM").timer().count());
        Assert.assertEquals(1.0, registry.get("booking_submit_total").tag("result", "success").counter().count(), 0.001);
        Assert.assertEquals(1.0, registry.get("booking_submit_total").tag("result", "sold_out").counter().count(), 0.001);
        Assert.assertEquals(1.0, registry.get("booking_submit_total").tag("result", "idempotency_reject").counter().count(), 0.001);
        Assert.assertEquals(1.0, registry.get("booking_stock_reconcile_drift_total").tag("drift_type", "REDIS_DRIFT").counter().count(), 0.001);
        Assert.assertEquals(1.0, registry.get("outbox_events_total").tag("event_type", "ORDER_CREATED").tag("outcome", "sent").counter().count(), 0.001);
    }
}
