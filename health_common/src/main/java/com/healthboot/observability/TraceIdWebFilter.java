package com.healthboot.observability;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * HTTP 入口全链路 TraceId 过滤器：
 * 自动复用合法的请求头 X-Trace-Id 或生成 32 位新 TraceId，写入 MDC 并在响应头回传 X-Trace-Id。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TraceIdWebFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String incoming = request == null ? null : request.getHeader(TraceIdContext.HEADER_TRACE_ID);
        String traceId = TraceIdContext.set(incoming);
        if (response != null) {
            response.setHeader(TraceIdContext.HEADER_TRACE_ID, traceId);
        }
        try {
            filterChain.doFilter(request, response);
        } finally {
            TraceIdContext.clear();
        }
    }
}
