package com.drizzlepal.commons.gateway.filter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;

import com.drizzlepal.commons.gateway.config.GatewayProperties;
import com.drizzlepal.commons.gateway.util.GatewayLogUtils;
import com.drizzlepal.commons.logging.LogContext;

/**
 * 接口访问日志过滤器：在请求入口统一记录 method/uri/status/耗时/客户端 IP/traceId， 落在
 * {@code trace.log}（带 TRACE Marker），供请求级观测使用。请求信息优先 取用
 * {@link GatewayRequestContext}（由最外层 RequestContextFilter 提供），
 * 无上下文时回退到直接从请求对象解析。
 * <p>
 * 支持按路径前缀限流（如轮询接口 /api/contents 5 秒内只记录一次），
 * 限流维度可选：PATH、IP、DEVICE_ID、IP_PATH、DEVICE_PATH。
 * <p>
 * 限流检查异常时静默降级，不影响业务请求。
 * </p>
 */
public class AccessLogFilterOrder02 implements Filter {

    private final GatewayProperties gatewayProperties;
    private final ConcurrentHashMap<String, Long> lastRecordTime = new ConcurrentHashMap<>();

    public AccessLogFilterOrder02(GatewayProperties gatewayProperties) {
        this.gatewayProperties = gatewayProperties;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        jakarta.servlet.http.HttpServletRequest httpRequest = (jakarta.servlet.http.HttpServletRequest) request;
        String path = httpRequest.getServletPath();

        // Check rate limit - graceful degradation on error
        try {
            if (shouldRateLimit(path, httpRequest)) {
                chain.doFilter(request, response);
                return;
            }
        } catch (Throwable e) {
            // Rate limit check failed, skip rate limiting and continue with logging
        }

        long start = System.currentTimeMillis();
        try {
            chain.doFilter(request, response);
        } finally {
            GatewayLogUtils.trace(start);
        }
    }

    private boolean shouldRateLimit(String path, jakarta.servlet.http.HttpServletRequest request) {
        if (path == null || gatewayProperties.getAccessLogRateLimit() == null) {
            return false;
        }

        Map<String, Long> rateLimitConfig = gatewayProperties.getAccessLogRateLimit();
        if (rateLimitConfig.isEmpty()) {
            return false;
        }

        // Find matching path prefix (longest match)
        String matchedPrefix = null;
        Long intervalMs = null;
        for (Map.Entry<String, Long> entry : rateLimitConfig.entrySet()) {
            String prefix = entry.getKey();
            if (path.startsWith(prefix)) {
                if (matchedPrefix == null || prefix.length() > matchedPrefix.length()) {
                    matchedPrefix = prefix;
                    intervalMs = entry.getValue();
                }
            }
        }

        if (matchedPrefix == null || intervalMs == null) {
            return false;
        }

        // Build rate limit key based on strategy
        String key = buildRateLimitKey(path, matchedPrefix, request);
        long now = System.currentTimeMillis();
        Long last = lastRecordTime.get(key);

        if (last != null && now - last < intervalMs) {
            return true; // Rate limited - skip logging
        }

        lastRecordTime.put(key, now);
        return false;
    }

    private String buildRateLimitKey(String path, String matchedPrefix, jakarta.servlet.http.HttpServletRequest request) {
        GatewayProperties.AccessLogRateLimitKeyStrategy strategy = gatewayProperties.getAccessLogRateLimitKeyStrategy();
        if (strategy == null) {
            strategy = GatewayProperties.AccessLogRateLimitKeyStrategy.PATH;
        }

        StringBuilder key = new StringBuilder();
        key.append(matchedPrefix).append("|");

        switch (strategy) {
            case IP_PATH:
                key.append(getClientIp(request)).append("|").append(path);
                break;
            case DEVICE_PATH:
                key.append(getDeviceId(request)).append("|").append(path);
                break;
            case IP:
                key.append(getClientIp(request));
                break;
            case DEVICE_ID:
                key.append(getDeviceId(request));
                break;
            case PATH:
            default:
                key.append(path);
                break;
        }

        return key.toString();
    }

    private String getClientIp(jakarta.servlet.http.HttpServletRequest request) {
        String ip = LogContext.getRemoteClientIp().orElse(null);
        if (ip == null) {
            ip = request.getHeader("X-Forwarded-For");
            if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
                ip = request.getHeader("X-Real-IP");
            }
            if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
                ip = request.getRemoteAddr();
            }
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