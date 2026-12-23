package com.healthboot.observability;

import org.apache.dubbo.common.URL;
import org.apache.dubbo.rpc.AppResponse;
import org.apache.dubbo.rpc.Invocation;
import org.apache.dubbo.rpc.Invoker;
import org.apache.dubbo.rpc.Result;
import org.apache.dubbo.rpc.RpcContext;
import org.apache.dubbo.rpc.RpcException;
import org.apache.dubbo.rpc.RpcInvocation;
import org.junit.After;
import org.junit.Assert;
import org.junit.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Phase V3-1 全链路 TraceId 透传测试：
 * 覆盖 HTTP Filter（复用/生成/响应头回写/清理）、异步线程包装透传、Dubbo Consumer -> Provider SPI Filter 双向透传。
 */
public class TraceIdPropagationTest {

    @After
    public void tearDown() {
        TraceIdContext.clear();
        RpcContext.removeContext();
        RpcContext.removeClientAttachment();
        RpcContext.removeServerAttachment();
    }

    @Test
    public void testWebFilterPropagatesAndCleansMdc() throws Exception {
        TraceIdWebFilter filter = new TraceIdWebFilter();
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/ai/chat/stream");
        req.addHeader(TraceIdContext.HEADER_TRACE_ID, "trace_demo_20261223_001");
        MockHttpServletResponse resp = new MockHttpServletResponse();

        final AtomicReference<String> insideMdc = new AtomicReference<>();
        final AtomicReference<String> insideCtx = new AtomicReference<>();
        MockFilterChain chain = new MockFilterChain(new HttpServlet() {
            @Override
            protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
                insideMdc.set(MDC.get(TraceIdContext.MDC_TRACE_ID));
                insideCtx.set(TraceIdContext.get());
            }
        });

        filter.doFilter(req, resp, chain);

        Assert.assertEquals("trace_demo_20261223_001", insideCtx.get());
        Assert.assertEquals("trace_demo_20261223_001", insideMdc.get());
        Assert.assertEquals("trace_demo_20261223_001", resp.getHeader(TraceIdContext.HEADER_TRACE_ID));
        Assert.assertNull("MDC must be cleaned after request finishes", MDC.get(TraceIdContext.MDC_TRACE_ID));
        Assert.assertNull(TraceIdContext.get());
    }

    @Test
    public void testAsyncWrapRunnableInheritsAndCleansTraceId() throws Exception {
        TraceIdContext.set("trace_async_parent_999");
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            final AtomicReference<String> workerSeenMdc = new AtomicReference<>();
            final AtomicReference<String> workerSeenCtx = new AtomicReference<>();
            Future<?> future = executor.submit(TraceIdContext.wrapRunnable(() -> {
                workerSeenMdc.set(MDC.get(TraceIdContext.MDC_TRACE_ID));
                workerSeenCtx.set(TraceIdContext.get());
            }));
            future.get();
            Assert.assertEquals("trace_async_parent_999", workerSeenCtx.get());
            Assert.assertEquals("trace_async_parent_999", workerSeenMdc.get());

            // 确认工作线程在任务完成后已清理 MDC，无污染
            Future<String> afterClean = executor.submit(() -> MDC.get(TraceIdContext.MDC_TRACE_ID));
            Assert.assertNull(afterClean.get());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    public void testDubboFilterConsumerToProviderPropagation() {
        TraceIdDubboFilter filter = new TraceIdDubboFilter();
        TraceIdContext.set("trace_dubbo_e2e_2026");

        RpcInvocation invocation = new RpcInvocation();
        invocation.setMethodName("healthChatStructured");

        // 1. Consumer 侧把当前 TraceId 写入 attachment
        Invoker<Object> consumerInvoker = stubInvoker(URL.valueOf("dubbo://127.0.0.1:20881/Demo?side=consumer"),
                inv -> new AppResponse("ok"));
        filter.invoke(consumerInvoker, invocation);
        Assert.assertEquals("trace_dubbo_e2e_2026", invocation.getAttachment(TraceIdContext.DUBBO_ATTACHMENT_KEY));

        // 模拟跨进程进入 Provider 线程（先清空当前线程上下文）
        TraceIdContext.clear();
        Assert.assertNull(TraceIdContext.get());

        // 2. Provider 侧从 attachment 提取 TraceId 绑定到 MDC，调用结束后恢复为空
        final AtomicReference<String> providerSeenMdc = new AtomicReference<>();
        final AtomicReference<String> providerSeenCtx = new AtomicReference<>();
        Invoker<Object> providerInvoker = stubInvoker(URL.valueOf("dubbo://127.0.0.1:20881/Demo?side=provider"),
                inv -> {
                    providerSeenMdc.set(MDC.get(TraceIdContext.MDC_TRACE_ID));
                    providerSeenCtx.set(TraceIdContext.get());
                    return new AppResponse("ok");
                });
        filter.invoke(providerInvoker, invocation);

        Assert.assertEquals("trace_dubbo_e2e_2026", providerSeenCtx.get());
        Assert.assertEquals("trace_dubbo_e2e_2026", providerSeenMdc.get());
        Assert.assertNull(MDC.get(TraceIdContext.MDC_TRACE_ID));
    }

    private Invoker<Object> stubInvoker(final URL url, final java.util.function.Function<Invocation, Result> handler) {
        return new Invoker<Object>() {
            @Override
            public Class<Object> getInterface() {
                return Object.class;
            }

            @Override
            public Result invoke(Invocation invocation) throws RpcException {
                return handler.apply(invocation);
            }

            @Override
            public URL getUrl() {
                return url;
            }

            @Override
            public boolean isAvailable() {
                return true;
            }

            @Override
            public void destroy() {
            }
        };
    }
}
