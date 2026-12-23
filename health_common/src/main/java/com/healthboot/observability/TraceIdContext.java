package com.healthboot.observability;

import org.slf4j.MDC;

import java.util.UUID;
import java.util.regex.Pattern;

/**
 * 全链路追踪上下文（HTTP -> Dubbo Consumer -> Dubbo Provider -> Async Worker -> Audit Log）：
 * 基于 ThreadLocal + SLF4J MDC 双写，支持安全清洗外部传入的 X-Trace-Id 并向异步线程透传。
 */
public final class TraceIdContext {

    public static final String HEADER_TRACE_ID = "X-Trace-Id";
    public static final String MDC_TRACE_ID = "traceId";
    public static final String DUBBO_ATTACHMENT_KEY = "X-Trace-Id";

    private static final Pattern SAFE_TRACE_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{8,64}$");
    private static final ThreadLocal<String> HOLDER = new ThreadLocal<>();

    private TraceIdContext() {
    }

    public static String newTraceId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    public static String sanitizeOrGenerate(String candidate) {
        if (candidate != null) {
            String trimmed = candidate.trim();
            if (SAFE_TRACE_PATTERN.matcher(trimmed).matches()) {
                return trimmed;
            }
        }
        return newTraceId();
    }

    public static String get() {
        String id = HOLDER.get();
        if (id != null && !id.isEmpty()) {
            return id;
        }
        String mdc = MDC.get(MDC_TRACE_ID);
        return (mdc == null || mdc.trim().isEmpty()) ? null : mdc.trim();
    }

    public static String getOrCreate() {
        String current = get();
        if (current != null) {
            return current;
        }
        String generated = newTraceId();
        set(generated);
        return generated;
    }

    public static String set(String traceId) {
        String safe = sanitizeOrGenerate(traceId);
        HOLDER.set(safe);
        MDC.put(MDC_TRACE_ID, safe);
        return safe;
    }

    public static void restore(String previousTraceId) {
        if (previousTraceId == null || previousTraceId.trim().isEmpty()) {
            clear();
        } else {
            HOLDER.set(previousTraceId);
            MDC.put(MDC_TRACE_ID, previousTraceId);
        }
    }

    public static void clear() {
        HOLDER.remove();
        MDC.remove(MDC_TRACE_ID);
    }

    /**
     * 包装异步任务，保证提交线程的 traceId 透传到后台线程池并在结束后清理 MDC，防止线程复用污染。
     */
    public static Runnable wrapRunnable(final Runnable task) {
        final String parentTraceId = get();
        return new Runnable() {
            @Override
            public void run() {
                String prev = get();
                try {
                    if (parentTraceId != null) {
                        set(parentTraceId);
                    }
                    task.run();
                } finally {
                    restore(prev);
                }
            }
        };
    }
}
