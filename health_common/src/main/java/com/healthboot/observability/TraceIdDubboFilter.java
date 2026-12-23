package com.healthboot.observability;

import org.apache.dubbo.common.constants.CommonConstants;
import org.apache.dubbo.common.extension.Activate;
import org.apache.dubbo.rpc.Filter;
import org.apache.dubbo.rpc.Invocation;
import org.apache.dubbo.rpc.Invoker;
import org.apache.dubbo.rpc.Result;
import org.apache.dubbo.rpc.RpcContext;
import org.apache.dubbo.rpc.RpcException;

/**
 * Dubbo 3.x SPI 全链路 TraceId 透传过滤器：
 * - Consumer 侧将当前线程 TraceId 写入 ClientAttachment 与 Invocation Attachment；
 * - Provider 侧提取远端 TraceId 写入本地 ThreadLocal + SLF4J MDC，调用完成后安全恢复/清理。
 */
@Activate(group = {CommonConstants.CONSUMER, CommonConstants.PROVIDER})
public class TraceIdDubboFilter implements Filter {

    @Override
    public Result invoke(Invoker<?> invoker, Invocation invocation) throws RpcException {
        boolean isProviderSide = isProviderSide(invoker);
        if (isProviderSide) {
            String previous = TraceIdContext.get();
            String remoteTraceId = extractRemoteTraceId(invocation);
            TraceIdContext.set(remoteTraceId);
            try {
                return invoker.invoke(invocation);
            } finally {
                TraceIdContext.restore(previous);
            }
        } else {
            String traceId = TraceIdContext.getOrCreate();
            try {
                RpcContext.getClientAttachment().setAttachment(TraceIdContext.DUBBO_ATTACHMENT_KEY, traceId);
            } catch (Throwable ignored) {
            }
            if (invocation != null) {
                invocation.setAttachment(TraceIdContext.DUBBO_ATTACHMENT_KEY, traceId);
            }
            return invoker.invoke(invocation);
        }
    }

    private boolean isProviderSide(Invoker<?> invoker) {
        if (invoker != null && invoker.getUrl() != null) {
            String side = invoker.getUrl().getParameter(CommonConstants.SIDE_KEY);
            if (CommonConstants.PROVIDER_SIDE.equalsIgnoreCase(side)) {
                return true;
            }
            if (CommonConstants.CONSUMER_SIDE.equalsIgnoreCase(side)) {
                return false;
            }
        }
        try {
            return RpcContext.getServiceContext().isProviderSide();
        } catch (Throwable ignored) {
            return false;
        }
    }

    private String extractRemoteTraceId(Invocation invocation) {
        if (invocation != null) {
            String fromInv = invocation.getAttachment(TraceIdContext.DUBBO_ATTACHMENT_KEY);
            if (fromInv != null && !fromInv.trim().isEmpty()) {
                return fromInv;
            }
        }
        try {
            String fromServer = RpcContext.getServerAttachment().getAttachment(TraceIdContext.DUBBO_ATTACHMENT_KEY);
            if (fromServer != null && !fromServer.trim().isEmpty()) {
                return fromServer;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }
}
