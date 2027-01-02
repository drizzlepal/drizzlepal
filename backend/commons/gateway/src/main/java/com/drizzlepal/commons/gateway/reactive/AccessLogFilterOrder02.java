package com.drizzlepal.commons.gateway.reactive;

import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;

import com.drizzlepal.commons.gateway.config.GatewayProperties;
import com.drizzlepal.commons.gateway.util.AccessLogSampler;
import com.drizzlepal.commons.gateway.util.GatewayLogUtils;
import com.drizzlepal.commons.logging.LogContext;

import reactor.core.publisher.Mono;

/**
 * Reactive 接口访问日志 WebFilter：在请求结束后统一记录 method/uri/status/耗时/客户端 IP/traceId，落在
 * {@code trace.log}（带 TRACE Marker）。
 * <p>
 * 请求信息优先取用 {@link GatewayRequestContext}（由 {@link RequestContextWebFilterOrder01} 提供），
 * 无上下文时回退到从 exchange 请求对象解析。
 * </p>
 * <p>
 * 支持按路径前缀限流（如轮询接口 /api/contents 5 秒内只记录一次），限流维度可选：PATH、IP、DEVICE_ID、IP_PATH、DEVICE_PATH。
 * 未显式配置的只读请求（GET/HEAD/OPTIONS）按 {@code access-log-read-only-interval-ms} 默认采样，
 * 4xx/5xx 响应始终记录；actuator/swagger/docs 等路径可整体排除。
 * </p>
 */
public class AccessLogFilterOrder02 implements WebFilter, Ordered {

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
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        long start = System.currentTimeMillis();
        return chain.filter(exchange).then(Mono.fromRunnable(() -> {
            if (!shouldSkip(exchange, path)) {
                HttpStatusCode status = exchange.getResponse().getStatusCode();
                int statusCode = status != null ? status.value() : HttpStatus.OK.value();
                LogContext.setRemoteClientIp(getClientIp(exchange));
                LogContext.setHttpStatus(statusCode);
                GatewayLogUtils.trace(start);
            }
        }));
    }

    /** 采样判断异常时降级为记录日志。 */
    private boolean shouldSkip(ServerWebExchange exchange, String path) {
        try {
            HttpStatusCode status = exchange.getResponse().getStatusCode();
            int statusCode = status != null ? status.value() : HttpStatus.OK.value();
            return accessLogSampler.shouldSkip(path, exchange.getRequest().getMethod().name(), statusCode,
                    getClientIp(exchange), getDeviceId(exchange));
        } catch (Throwable e) {
            // 采样失败不能影响业务，也不能漏记请求
            return false;
        }
    }

    private String getClientIp(ServerWebExchange exchange) {
        // 优先从代理头读取真实客户端 IP（Docker/反向代理场景下 remoteAddress 往往是 127.0.0.1 或网桥 IP）
        String ip = exchange.getRequest().getHeaders().getFirst("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = exchange.getRequest().getHeaders().getFirst("X-Real-IP");
        }
        // 兜底：前置 WebFilter 已透传到 LogContext 的值，再回退 remoteAddress
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = LogContext.getRemoteClientIp().orElse(null);
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = exchange.getRequest().getRemoteAddress() != null
                    ? exchange.getRequest().getRemoteAddress().getAddress().getHostAddress()
                    : "unknown";
        }
        return ip != null ? ip : "unknown";
    }

    private String getDeviceId(ServerWebExchange exchange) {
        String deviceId = LogContext.getDeviceId().orElse(null);
        if (deviceId == null) {
            deviceId = exchange.getRequest().getHeaders().getFirst("X-Device-Id");
        }
        return deviceId != null ? deviceId : "unknown";
    }
}
