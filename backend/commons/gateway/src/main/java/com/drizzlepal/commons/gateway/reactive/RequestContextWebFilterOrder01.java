package com.drizzlepal.commons.gateway.reactive;

import java.util.Map;

import org.springframework.core.Ordered;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;

import com.drizzlepal.commons.gateway.config.SpecHeaders;
import com.drizzlepal.commons.logging.LogContext;
import com.drizzlepal.commons.logging.TraceId;

import reactor.core.publisher.Mono;

/**
 * Reactive 请求上下文 WebFilter（最先执行）：在请求入口构建 {@link GatewayRequestContext} 存入
 * exchange attributes，并将 traceId 写入请求头供下游透传。
 *
 * <p>
 * 本过滤器在所有请求日志/统计/限流 WebFilter 之前执行，确保后续 Reactive 过滤器均能读取上下文。
 * </p>
 */
public class RequestContextWebFilterOrder01 implements WebFilter, Ordered {

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String forwarded = exchange.getRequest().getHeaders().getFirst(SpecHeaders.TRACE_ID);
        String traceId = (forwarded != null && !forwarded.isBlank()) ? forwarded : TraceId.getOrCreate();
        Map<String, String> mdcMap = new java.util.HashMap<>();
        mdcMap.put(LogContext.HTTP_METHOD, exchange.getRequest().getMethod().name());
        mdcMap.put(LogContext.HTTP_PATH, exchange.getRequest().getPath().value());
        mdcMap.put(LogContext.TRACE_ID, traceId);
        mdcMap.put(LogContext.REMOTE_CLIENT_IP, ReactiveAddressResolver.resolve(exchange.getRequest()));
        String userAgent = exchange.getRequest().getHeaders().getFirst(SpecHeaders.USER_AGENT);
        if (userAgent != null) {
            mdcMap.put(LogContext.USER_AGENT, userAgent);
        }
        Map<String, String> mdcMapAll = Map.copyOf(mdcMap);
        ServerWebExchange mutated = exchange.mutate().request(r -> r.headers(h -> h.set(SpecHeaders.TRACE_ID, traceId)))
                .build();
        return chain.filter(mutated).contextWrite(ctx -> ctx.put(MdcMapAccessor.KEY, mdcMapAll));
    }

}
