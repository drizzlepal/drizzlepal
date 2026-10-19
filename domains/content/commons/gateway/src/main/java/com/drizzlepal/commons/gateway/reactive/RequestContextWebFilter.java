package com.drizzlepal.commons.gateway.reactive;

import org.springframework.core.Ordered;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;

import com.drizzlepal.commons.gateway.context.GatewayRequestContext;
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
public class RequestContextWebFilter implements WebFilter, Ordered {

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String forwarded = exchange.getRequest().getHeaders().getFirst("X-Trace-Id");
        String traceId = (forwarded != null && !forwarded.isBlank()) ? forwarded : TraceId.getOrCreate();
        GatewayRequestContext context = new GatewayRequestContext(exchange.getRequest().getMethod().name(),
                exchange.getRequest().getPath().value(), ReactiveAddressResolver.resolve(exchange.getRequest()),
                traceId, null);
        GatewayExchangeContext.put(exchange, context);
        ServerWebExchange mutated = exchange.mutate().request(r -> r.headers(h -> h.set("X-Trace-Id", traceId)))
                .build();
        return chain.filter(mutated);
    }

}
