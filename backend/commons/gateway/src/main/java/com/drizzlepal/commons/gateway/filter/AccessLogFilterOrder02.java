package com.drizzlepal.commons.gateway.filter;

import java.io.IOException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletResponse;

import com.drizzlepal.commons.gateway.config.GatewayProperties;
import com.drizzlepal.commons.gateway.util.AccessLogSampler;
import com.drizzlepal.commons.gateway.util.GatewayLogUtils;
import com.drizzlepal.commons.logging.LogContext;

/**
 * 接口访问日志过滤器：在请求入口统一记录 method/uri/status/耗时/客户端 IP/traceId， 落在
 * {@code trace.log}（带 TRACE Marker），供请求级观测使用。请求信息优先 取用
 * {@link GatewayRequestContext}（由最外层 RequestContextFilter 提供），
 * 无上下文时回退到直接从请求对象解析。
 * <p>
 * 支持按路径前缀限流（如轮询接口 /api/contents 5 秒内只记录一次）， 限流维度可选：PATH、IP、DEVICE_ID、IP_PATH、DEVICE_PATH。
 * 未显式配置的只读请求（GET/HEAD/OPTIONS）按 {@code access-log-read-only-interval-ms} 默认采样，
 * 4xx/5xx 响应始终记录；actuator/swagger/docs 等路径可整体排除。
 * </p>
 * <p>
 * 采样检查异常时静默降级，不影响业务请求，也不会漏记错误请求。
 * </p>
 */
public class AccessLogFilterOrder02 implements Filter {

    /** 访问日志采样器。 */
    private final AccessLogSampler accessLogSampler;

    /** 未注入配置时使用默认配置（默认只读采样 5 秒、文档路径排除）。 */
    public AccessLogFilterOrder02() {
        this(new GatewayProperties());
    }

    /**
     * 构造访问日志过滤器。
     *
     * @param gatewayProperties 网关配置
     */
    public AccessLogFilterOrder02(GatewayProperties gatewayProperties) {
        this.accessLogSampler = new AccessLogSampler(gatewayProperties);
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        jakarta.servlet.http.HttpServletRequest httpRequest = (jakarta.servlet.http.HttpServletRequest) request;
        long start = System.currentTimeMillis();
        try {
            chain.doFilter(request, response);
        } finally {
            int status = response instanceof HttpServletResponse httpResponse ? httpResponse.getStatus() : 200;
            if (!shouldSkip(httpRequest, status)) {
                LogContext.setRemoteClientIp(getClientIp(httpRequest));
                LogContext.setHttpStatus(status);
                GatewayLogUtils.trace(start);
            }
        }
    }

    /** 采样判断异常时降级为记录日志。 */
    private boolean shouldSkip(jakarta.servlet.http.HttpServletRequest request, int status) {
        try {
            return accessLogSampler.shouldSkip(resolvePath(request), request.getMethod(), status,
                    getClientIp(request), getDeviceId(request));
        } catch (Throwable e) {
            // 采样失败不能影响业务，也不能漏记请求
            return false;
        }
    }

    /** 优先使用 servletPath，缺失时回退到 requestURI（去掉 contextPath）。 */
    private String resolvePath(jakarta.servlet.http.HttpServletRequest request) {
        String path = request.getServletPath();
        if (path == null || path.isEmpty()) {
            path = request.getRequestURI();
            String contextPath = request.getContextPath();
            if (path != null && contextPath != null && !contextPath.isEmpty() && path.startsWith(contextPath)) {
                path = path.substring(contextPath.length());
            }
        }
        return path != null ? path : "";
    }

    private String getClientIp(jakarta.servlet.http.HttpServletRequest request) {
        // 优先从代理头读取真实客户端 IP（Docker/反向代理场景下 remoteAddr 往往是 127.0.0.1 或网桥 IP）
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        // 兜底：前置 Filter 已透传到 LogContext 的值，再回退 remoteAddr
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = LogContext.getRemoteClientIp().orElse(null);
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        return ip != null ? ip : "unknown";
    }

    private String getDeviceId(jakarta.servlet.http.HttpServletRequest request) {
        String deviceId = LogContext.getDeviceId().orElse(null);
        if (deviceId == null) {
            deviceId = request.getHeader("X-Device-Id");
        }
        return deviceId != null ? deviceId : "unknown";
    }
}
