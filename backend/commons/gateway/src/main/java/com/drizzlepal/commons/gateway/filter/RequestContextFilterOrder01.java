package com.drizzlepal.commons.gateway.filter;

import java.io.IOException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;

import com.drizzlepal.commons.gateway.util.RemoteAddressResolver;
import com.drizzlepal.commons.logging.LogContext;
import com.drizzlepal.commons.logging.TraceId;

/**
 * 请求上下文过滤器（MVC 专用）：作为网关 Filter 链最外层，在请求入口构建并绑定
 * {@link GatewayRequestContext}，请求结束后在 {@code finally} 中解绑， 供后续过滤器共享同一份请求信息。
 */
public class RequestContextFilterOrder01 implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (request instanceof HttpServletRequest httpRequest) {
            // 优先从请求头 X-Trace-Id 读取链路 ID（由前端或上游网关透传），缺省再从 MDC 获取或自动生成
            String traceId = httpRequest.getHeader(TraceId.HTTP_HEADER);
            if (traceId == null) {
                throw new IllegalArgumentException("非法请求，缺少请求头 X-Trace-Id。");
            }
            LogContext.setTraceId(traceId);
            LogContext.setTraceId(traceId);
            LogContext.setDeviceId(httpRequest.getHeader("X-Device-Id"));
            LogContext.setRemoteClientIp(RemoteAddressResolver.resolve(httpRequest));
            LogContext.setHttpPath(httpRequest.getRequestURI());
            LogContext.setHttpMethod(httpRequest.getMethod());
            try {
                chain.doFilter(request, response);
            } finally {
                LogContext.clear();
            }
            return;
        }
        chain.doFilter(request, response);
    }

}
