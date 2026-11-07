package com.drizzlepal.commons.gateway.reactive;

import java.nio.charset.StandardCharsets;

import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;

import com.drizzlepal.commons.gateway.config.GatewayProperties.KeyStrategy;
import com.drizzlepal.commons.gateway.config.GatewayProperties.RateLimit;
import com.drizzlepal.commons.gateway.service.ReactiveRateLimitService;
import com.drizzlepal.commons.logging.LogContext;
import com.drizzlepal.commons.logging.TraceId;
import com.drizzlepal.domains.common.domain.exception.ErrorResponse;
import com.fasterxml.jackson.databind.ObjectMapper;

import reactor.core.publisher.Mono;

/**
 * Reactive 限流 WebFilter：按配置维度（IP / IP+路径）对请求做滑动窗口限流，超限直接返回 429 并序列化为 统一的
 * {@link ErrorResponse}（code=RATE_LIMITED）。客户端 IP 与路径优先取用
 * {@link GatewayRequestContext}，无上下文时回退到 exchange 请求对象。
 */
public class RateLimitWebFilterOrder04 implements WebFilter, Ordered {

    /**
     * Reactive 限流服务，执行基于 Redis ZSet 滑动窗口的请求配额判断。
     */
    private final ReactiveRateLimitService rateLimitService;
    /**
     * 限流配置，包含限制阈值、窗口长度与排除路径等。
     */
    private final RateLimit config;
    /**
     * Jackson 对象映射器，用于将 429 响应体序列化为统一的 ErrorResponse JSON。
     */
    private final ObjectMapper objectMapper;

    /**
     * 构造 Reactive 限流过滤器。
     */
    public RateLimitWebFilterOrder04(ReactiveRateLimitService rateLimitService, RateLimit config,
            ObjectMapper objectMapper) {
        this.rateLimitService = rateLimitService;
        this.config = config;
        this.objectMapper = objectMapper;
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 30;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String uri = LogContext.getHttpPath().orElseGet(() -> exchange.getRequest().getPath().value());
        if (isExcluded(uri)) {
            return chain.filter(exchange);
        }
        String key = resolveKey(exchange);
        return rateLimitService.tryAcquire(key, config.getLimit(), config.getWindowSeconds()).flatMap(allowed -> {
            if (allowed) {
                return chain.filter(exchange);
            }
            return writeTooManyRequests(exchange);
        });
    }

    private String resolveKey(ServerWebExchange exchange) {
        String ip = LogContext.getRemoteClientIp()
                .orElseGet(() -> ReactiveAddressResolver.resolve(exchange.getRequest()));
        if (config.getKeyStrategy() == KeyStrategy.IP) {
            return rateLimitService.buildKey("ip:" + ip);
        }
        String path = LogContext.getHttpPath().orElseGet(() -> exchange.getRequest().getPath().value());
        return rateLimitService.buildKey("ip:" + ip + ":path:" + path);
    }

    private boolean isExcluded(String uri) {
        for (String prefix : config.getExcludePaths()) {
            if (uri.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private Mono<Void> writeTooManyRequests(ServerWebExchange exchange) {
        exchange.getResponse().setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        byte[] bytes;
        try {
            bytes = objectMapper
                    .writeValueAsBytes(new ErrorResponse("RATE_LIMITED", "SYSTEM", "请求过于频繁，请稍后再试", TraceId.get()));
        } catch (Exception ex) {
            bytes = "{\"code\":\"RATE_LIMITED\",\"type\":\"SYSTEM\",\"message\":\"请求过于频繁\"}"
                    .getBytes(StandardCharsets.UTF_8);
        }
        DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(bytes);
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }

}
