package com.drizzlepal.commons.gateway.reactive;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.core.Ordered;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;

import com.drizzlepal.commons.gateway.config.GatewayProperties;
import com.drizzlepal.commons.gateway.util.GatewayLogUtils;
import com.drizzlepal.commons.logging.LogContext;

import reactor.core.publisher.Mono;

/**
 * Reactive 接口访问日志 WebFilter：在请求结束后统一记录 method/uri/status/耗时/客户端 IP/traceId，落在
 * {@code trace.log}（带 TRACE Marker）。
 * <p>
 * 请求信息优先取用 {@link GatewayRequestContext}（由
 * {@link RequestContextWebFilterOrder01} 提供）， 无上下文时回退到从 exchange 请求对象解析。
 * </p>
 * <p>
 * 支持按路径前缀限流（如轮询接口 /api/contents 5 秒内只记录一次），
 * 限流维度可选：PATH、IP、DEVICE_ID、IP_PATH、DEVICE_PATH。
 * </p>
 */
public class AccessLogFilterOrder02 implements WebFilter, Ordered {

    private final GatewayProperties gatewayProperties;
    private final ConcurrentHashMap<String, Long> lastRecordTime = new ConcurrentHashMap<>();

    public AccessLogFilterOrder02(GatewayProperties gatewayProperties) {
        this.gatewayProperties = gatewayProperties;
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String path = exchange.getRequest().getPath().value();

        // Check rate limit - graceful degradation on error
        try {
            if (shouldRateLimit(path, exchange)) {
                return chain.filter(exchange);
            }
        } catch (Throwable e) {
            // Rate limit check failed, skip rate limiting and continue with logging
        }

        long start = System.currentTimeMillis();
        return chain.filter(exchange).then(Mono.fromRunnable(() -> {
            GatewayLogUtils.trace(start);
        }));
    }

    private boolean shouldRateLimit(String path, ServerWebExchange exchange) {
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
        String key = buildRateLimitKey(path, matchedPrefix, exchange);
        long now = System.currentTimeMillis();
        Long last = lastRecordTime.get(key);

        if (last != null && now - last < intervalMs) {
            return true; // Rate limited - skip logging
        }

        lastRecordTime.put(key, now);
        return false;
    }

    private String buildRateLimitKey(String path, String matchedPrefix, ServerWebExchange exchange) {
        GatewayProperties.AccessLogRateLimitKeyStrategy strategy = gatewayProperties.getAccessLogRateLimitKeyStrategy();
        if (strategy == null) {
            strategy = GatewayProperties.AccessLogRateLimitKeyStrategy.PATH;
        }

        StringBuilder key = new StringBuilder();
        key.append(matchedPrefix).append("|");

        switch (strategy) {
            case IP_PATH:
                key.append(getClientIp(exchange)).append("|").append(path);
                break;
            case DEVICE_PATH:
                key.append(getDeviceId(exchange)).append("|").append(path);
                break;
            case IP:
                key.append(getClientIp(exchange));
                break;
            case DEVICE_ID:
                key.append(getDeviceId(exchange));
                break;
            case PATH:
            default:
                key.append(path);
                break;
        }

        return key.toString();
    }

    private String getClientIp(ServerWebExchange exchange) {
        String ip = LogContext.getRemoteClientIp().orElse(null);
        if (ip == null) {
            ip = exchange.getRequest().getHeaders().getFirst("X-Forwarded-For");
            if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
                ip = exchange.getRequest().getHeaders().getFirst("X-Real-IP");
            }
            if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
                ip = exchange.getRequest().getRemoteAddress() != null
                        ? exchange.getRequest().getRemoteAddress().getAddress().getHostAddress()
                        : "unknown";
            }
        }
        return ip != null ? ip : "unknown";
    }

    private String getDeviceId(ServerWebExchange exchange) {
        return LogContext.getDeviceId().orElse("unknown");
    }
}