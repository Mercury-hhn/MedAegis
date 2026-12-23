package com.healthboot.observability;

import com.healthboot.ai.LlmCircuitBreaker;
import com.healthboot.ai.LlmProviderRouter;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 统一可观测性指标采集器（Micrometer -> Prometheus）：
 * 集中埋点 AI 治理、LLM 首字延迟（TTFT）、熔断状态、活跃 SSE 连接、预约高并发防重/防超卖、库存对账漂移与 Outbox 事件指标。
 */
@Component
public class HealthMetricsRecorder {

    private static volatile HealthMetricsRecorder INSTANCE;

    private final MeterRegistry registry;
    private final AtomicInteger activeSseConnections = new AtomicInteger(0);
    private final Set<String> registeredBreakerGauges = ConcurrentHashMap.newKeySet();

    @Autowired(required = false)
    public HealthMetricsRecorder(@Autowired(required = false) MeterRegistry registry) {
        this.registry = registry;
        INSTANCE = this;
        bindBaseGauges();
    }

    @PostConstruct
    public void init() {
        INSTANCE = this;
        bindBaseGauges();
    }

    public static HealthMetricsRecorder current() {
        return INSTANCE;
    }

    public static void bindForTest(HealthMetricsRecorder recorder) {
        INSTANCE = recorder;
    }

    private void bindBaseGauges() {
        if (registry == null) {
            return;
        }
        Gauge.builder("sse_active_connections", activeSseConnections, AtomicInteger::get)
                .description("Current active AI SSE streaming connections")
                .register(registry);
        syncCircuitBreakerGauges();
    }

    public void syncCircuitBreakerGauges() {
        if (registry == null) {
            return;
        }
        for (Map.Entry<String, LlmCircuitBreaker> entry : LlmProviderRouter.getGlobalBreakers().entrySet()) {
            final String provider = sanitizeTag(entry.getKey());
            if (registeredBreakerGauges.add(provider)) {
                final LlmCircuitBreaker cb = entry.getValue();
                Gauge.builder("ai_circuit_breaker_state", cb, LlmCircuitBreaker::getStateNumeric)
                        .description("LLM provider circuit breaker state (0=CLOSED, 1=HALF_OPEN, 2=OPEN)")
                        .tag("provider", provider)
                        .register(registry);
            }
        }
    }

    public void recordAiRequest(String scene,
                                String provider,
                                String guardrailAction,
                                boolean fallbackUsed,
                                String status,
                                int latencyMs,
                                int ttftMs,
                                int promptTokens,
                                int completionTokens) {
        if (registry == null) {
            return;
        }
        String sc = sanitizeTag(scene);
        String pv = sanitizeTag(provider);
        String ga = sanitizeTag(guardrailAction);
        String fb = fallbackUsed ? "true" : "false";
        String st = sanitizeTag(status);

        Counter.builder("ai_requests_total")
                .description("Total AI requests by scene, provider, guardrail action and fallback status")
                .tag("scene", sc)
                .tag("provider", pv)
                .tag("guardrail_action", ga)
                .tag("fallback", fb)
                .tag("status", st)
                .register(registry)
                .increment();

        if (latencyMs >= 0) {
            Timer.builder("ai_chat_latency_seconds")
                    .description("End-to-end AI request latency")
                    .tag("scene", sc)
                    .tag("provider", pv)
                    .publishPercentileHistogram(true)
                    .register(registry)
                    .record(latencyMs, TimeUnit.MILLISECONDS);
        }

        if (ttftMs > 0) {
            Timer.builder("ai_llm_ttft_seconds")
                    .description("LLM Time To First Token (TTFT)")
                    .tag("provider", pv)
                    .publishPercentileHistogram(true)
                    .register(registry)
                    .record(ttftMs, TimeUnit.MILLISECONDS);
        }

        if (promptTokens > 0) {
            Counter.builder("ai_tokens_total")
                    .description("Total LLM tokens consumed")
                    .tag("type", "prompt")
                    .tag("provider", pv)
                    .register(registry)
                    .increment(promptTokens);
        }
        if (completionTokens > 0) {
            Counter.builder("ai_tokens_total")
                    .description("Total LLM tokens consumed")
                    .tag("type", "completion")
                    .tag("provider", pv)
                    .register(registry)
                    .increment(completionTokens);
        }
        syncCircuitBreakerGauges();
    }

    public void incrementSseActive() {
        activeSseConnections.incrementAndGet();
    }

    public void decrementSseActive() {
        activeSseConnections.updateAndGet(v -> Math.max(0, v - 1));
    }

    public int getActiveSseConnections() {
        return activeSseConnections.get();
    }

    public void recordBookingSubmit(String channel, String result) {
        if (registry == null) {
            return;
        }
        Counter.builder("booking_submit_total")
                .description("Booking submission outcomes")
                .tag("channel", sanitizeTag(channel))
                .tag("result", sanitizeTag(result))
                .register(registry)
                .increment();
    }

    public void recordStockReconcileDrift(String driftType, boolean repaired) {
        if (registry == null) {
            return;
        }
        Counter.builder("booking_stock_reconcile_drift_total")
                .description("Booking stock reconciliation drifts detected between MySQL and Redis")
                .tag("drift_type", sanitizeTag(driftType))
                .tag("repaired", repaired ? "true" : "false")
                .register(registry)
                .increment();
    }

    public void recordOutboxEvent(String eventType, String outcome) {
        if (registry == null) {
            return;
        }
        Counter.builder("outbox_events_total")
                .description("Transactional Outbox event lifecycle counts")
                .tag("event_type", sanitizeTag(eventType))
                .tag("outcome", sanitizeTag(outcome))
                .register(registry)
                .increment();
    }

    public static void recordAiRequestSafe(String scene,
                                           String provider,
                                           String guardrailAction,
                                           boolean fallbackUsed,
                                           String status,
                                           int latencyMs,
                                           int ttftMs,
                                           int promptTokens,
                                           int completionTokens) {
        HealthMetricsRecorder rec = INSTANCE;
        if (rec != null) {
            rec.recordAiRequest(scene, provider, guardrailAction, fallbackUsed, status,
                    latencyMs, ttftMs, promptTokens, completionTokens);
        }
    }

    public static void recordBookingSubmitSafe(String channel, String result) {
        HealthMetricsRecorder rec = INSTANCE;
        if (rec != null) {
            rec.recordBookingSubmit(channel, result);
        }
    }

    public static void recordStockReconcileDriftSafe(String driftType, boolean repaired) {
        HealthMetricsRecorder rec = INSTANCE;
        if (rec != null) {
            rec.recordStockReconcileDrift(driftType, repaired);
        }
    }

    public static void recordOutboxEventSafe(String eventType, String outcome) {
        HealthMetricsRecorder rec = INSTANCE;
        if (rec != null) {
            rec.recordOutboxEvent(eventType, outcome);
        }
    }

    private String sanitizeTag(String val) {
        if (val == null || val.trim().isEmpty()) {
            return "unknown";
        }
        return val.trim();
    }
}
