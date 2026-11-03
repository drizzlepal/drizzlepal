package com.drizzlepal.commons.gateway.reactive;

import org.springframework.core.Ordered;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;

import com.drizzlepal.commons.gateway.context.GatewayRequestContext;
import com.drizzlepal.commons.gateway.util.GatewayLogUtils;

import reactor.core.publisher.Mono;

/**
 * Reactive 接口访问日志 WebFilter：在请求结束后统一记录 method/uri/status/耗时/客户端 IP/traceId，落在
 * {@code interface.log}（带 INTERFACE Marker）。
 *
 * <p>
 * 请求信息优先取用 {@link GatewayRequestContext}（由 {@link RequestContextWebFilter} 提供），
 * 无上下文时回退到从 exchange 请求对象解析。
 * </p>
 */
public class AccessLogFilter implements WebFilter, Ordered {

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        long start = System.currentTimeMillis();
        return chain.filter(exchange).then(Mono.fromRunnable(() -> {
            GatewayExchangeContext.from(exchange).ifPresentOrElse(context -> GatewayLogUtils.trace(exchange, context),
                    () -> GatewayLogUtils.trace(exchange, start));
        }));
    }

}
