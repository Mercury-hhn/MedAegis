package com.healthboot.ai;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.LongSupplier;

/**
 * 轻量级无锁原子状态机熔断器（CLOSED -> OPEN -> HALF_OPEN -> CLOSED）：
 * - CLOSED：正常放行，连续失败次数达到 failureThreshold 后原子切换为 OPEN；
 * - OPEN：在 openDurationMs 窗口内直接快速失败/短路（零超时开销），窗口到期后由首个请求 CAS 切入 HALF_OPEN；
 * - HALF_OPEN：仅允许最多 halfOpenMaxProbes 个并发探测请求通过；探测成功即恢复 CLOSED，探测失败立即重新打开 OPEN。
 */
public class LlmCircuitBreaker {

    public enum State {
        CLOSED,
        OPEN,
        HALF_OPEN
    }

    public static final int DEFAULT_FAILURE_THRESHOLD = 3;
    public static final long DEFAULT_OPEN_DURATION_MS = 30000L;
    public static final int DEFAULT_HALF_OPEN_MAX_PROBES = 1;

    private final String providerName;
    private final int failureThreshold;
    private final long openDurationMs;
    private final int halfOpenMaxProbes;
    private final LongSupplier clockMs;

    private final AtomicReference<State> state = new AtomicReference<>(State.CLOSED);
    private final AtomicInteger consecutiveFailures = new AtomicInteger(0);
    private final AtomicInteger halfOpenInFlight = new AtomicInteger(0);
    private final AtomicLong openedAtMs = new AtomicLong(0L);
    private final AtomicLong totalSuccess = new AtomicLong(0L);
    private final AtomicLong totalFailure = new AtomicLong(0L);
    private final AtomicLong totalShortCircuited = new AtomicLong(0L);
    private final AtomicLong stateTransitions = new AtomicLong(0L);

    public LlmCircuitBreaker(String providerName) {
        this(
                providerName,
                AiEnvConfig.getInt("AI_CB_FAILURE_THRESHOLD", "ai.cb.failure-threshold", DEFAULT_FAILURE_THRESHOLD),
                AiEnvConfig.getInt("AI_CB_OPEN_DURATION_MS", "ai.cb.open-duration-ms", (int) DEFAULT_OPEN_DURATION_MS),
                AiEnvConfig.getInt("AI_CB_HALF_OPEN_PROBES", "ai.cb.half-open-probes", DEFAULT_HALF_OPEN_MAX_PROBES),
                System::currentTimeMillis
        );
    }

    public LlmCircuitBreaker(String providerName,
                             int failureThreshold,
                             long openDurationMs,
                             int halfOpenMaxProbes,
                             LongSupplier clockMs) {
        this.providerName = (providerName == null || providerName.trim().isEmpty()) ? "default" : providerName.trim();
        this.failureThreshold = failureThreshold <= 0 ? DEFAULT_FAILURE_THRESHOLD : failureThreshold;
        this.openDurationMs = openDurationMs <= 0 ? DEFAULT_OPEN_DURATION_MS : openDurationMs;
        this.halfOpenMaxProbes = halfOpenMaxProbes <= 0 ? DEFAULT_HALF_OPEN_MAX_PROBES : halfOpenMaxProbes;
        this.clockMs = clockMs == null ? System::currentTimeMillis : clockMs;
    }

    /**
     * 判断当前是否允许向该 Provider 发起调用。
     */
    public boolean allowRequest() {
        State current = state.get();
        if (current == State.CLOSED) {
            return true;
        }
        long now = clockMs.getAsLong();
        if (current == State.OPEN) {
            long elapsed = now - openedAtMs.get();
            if (elapsed < openDurationMs) {
                totalShortCircuited.incrementAndGet();
                return false;
            }
            // 熔断窗口到期，仅允许单个 CAS 赢家切入 HALF_OPEN 并立即占用首个探测名额
            if (state.compareAndSet(State.OPEN, State.HALF_OPEN)) {
                stateTransitions.incrementAndGet();
                halfOpenInFlight.set(1);
                return true;
            }
            // 其他并发线程此时看到 HALF_OPEN，尝试竞争剩余探测名额
            current = state.get();
        }

        if (current == State.HALF_OPEN) {
            while (true) {
                int inFlight = halfOpenInFlight.get();
                if (inFlight >= halfOpenMaxProbes) {
                    totalShortCircuited.incrementAndGet();
                    return false;
                }
                if (halfOpenInFlight.compareAndSet(inFlight, inFlight + 1)) {
                    return true;
                }
            }
        }
        return true;
    }

    public void recordSuccess() {
        totalSuccess.incrementAndGet();
        consecutiveFailures.set(0);
        State prev = state.getAndSet(State.CLOSED);
        if (prev != State.CLOSED) {
            stateTransitions.incrementAndGet();
            halfOpenInFlight.set(0);
        }
    }

    public void recordFailure() {
        totalFailure.incrementAndGet();
        State current = state.get();
        if (current == State.HALF_OPEN) {
            halfOpenInFlight.set(0);
            openedAtMs.set(clockMs.getAsLong());
            if (state.compareAndSet(State.HALF_OPEN, State.OPEN)) {
                stateTransitions.incrementAndGet();
            }
            return;
        }
        int fails = consecutiveFailures.incrementAndGet();
        if (fails >= failureThreshold) {
            openedAtMs.set(clockMs.getAsLong());
            if (state.compareAndSet(State.CLOSED, State.OPEN)) {
                stateTransitions.incrementAndGet();
            }
        }
    }

    public void reset() {
        state.set(State.CLOSED);
        consecutiveFailures.set(0);
        halfOpenInFlight.set(0);
        openedAtMs.set(0L);
    }

    public String getProviderName() {
        return providerName;
    }

    public State getState() {
        return state.get();
    }

    public int getStateNumeric() {
        State s = state.get();
        if (s == State.OPEN) {
            return 2;
        }
        if (s == State.HALF_OPEN) {
            return 1;
        }
        return 0;
    }

    public int getConsecutiveFailures() {
        return consecutiveFailures.get();
    }

    public long getTotalSuccess() {
        return totalSuccess.get();
    }

    public long getTotalFailure() {
        return totalFailure.get();
    }

    public long getTotalShortCircuited() {
        return totalShortCircuited.get();
    }

    public long getStateTransitions() {
        return stateTransitions.get();
    }

    public Map<String, Object> snapshot() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("providerName", providerName);
        map.put("state", state.get().name());
        map.put("stateCode", getStateNumeric());
        map.put("failureThreshold", failureThreshold);
        map.put("openDurationMs", openDurationMs);
        map.put("consecutiveFailures", consecutiveFailures.get());
        map.put("totalSuccess", totalSuccess.get());
        map.put("totalFailure", totalFailure.get());
        map.put("totalShortCircuited", totalShortCircuited.get());
        map.put("stateTransitions", stateTransitions.get());
        map.put("openedAtMs", openedAtMs.get());
        return map;
    }
}
