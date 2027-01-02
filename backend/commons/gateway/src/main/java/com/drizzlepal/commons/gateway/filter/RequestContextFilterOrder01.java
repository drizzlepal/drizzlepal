package com.drizzlepal.commons.gateway.filter;

import java.io.IOException;
import java.util.Optional;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;

import com.drizzlepal.commons.gateway.config.SpecHeaders;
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
            String requestURI = httpRequest.getRequestURI();
            // 优先从请求头 X-Trace-Id 读取链路 ID（由前端或上游网关透传），缺省再从 MDC 获取或自动生成
            String traceId = Optional.ofNullable(httpRequest.getHeader(SpecHeaders.TRACE_ID))
                    .orElseGet(() -> TraceId.getOrCreate());
            LogContext.setTraceId(traceId);
            LogContext.setTraceId(traceId);
            LogContext.setDeviceId(httpRequest.getHeader(SpecHeaders.DEVICE_ID));
            // 前端统一透传浏览器指纹（X-Device-Fingerprint），缺省回落 X-Device-Id，
            // 确保后端日志链路能记录到浏览器指纹。
            if (!LogContext.getDeviceId().isPresent()) {
                String fp = httpRequest.getHeader(SpecHeaders.DEVICE_FINGERPRINT);
                if (fp != null) {
                    LogContext.setDeviceId(fp);
                }
            }
            LogContext.setRemoteClientIp(RemoteAddressResolver.resolve(httpRequest));
            // 记录完整路径（含查询串），便于追踪日志还原请求参数（分页/检索/范围等）
            String queryString = httpRequest.getQueryString();
            LogContext.setHttpPath(queryString != null ? requestURI + "?" + queryString : requestURI);
            LogContext.setUserAgent(httpRequest.getHeader(SpecHeaders.USER_AGENT));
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
