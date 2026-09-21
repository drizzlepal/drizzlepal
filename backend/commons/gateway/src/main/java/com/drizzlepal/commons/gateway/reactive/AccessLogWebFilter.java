package com.drizzlepal.commons.gateway.reactive;

import org.springframework.core.Ordered;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;

import com.drizzlepal.commons.gateway.context.GatewayRequestContext;
import com.drizzlepal.commons.logging.LogUtils;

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
public class AccessLogWebFilter implements WebFilter, Ordered {

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        return chain.filter(exchange).then(Mono.fromRunnable(() -> {
            GatewayRequestContext context = GatewayExchangeContext.from(exchange).orElse(null);
            int status = exchange.getResponse().getStatusCode() != null
                    ? exchange.getResponse().getStatusCode().value()
                    : 0;
            if (context != null) {
                LogUtils.interfaceLog("ACCESS {} {} status={} cost={}ms ip={} traceId={}", context.getMethod(),
                        context.getPath(), status, System.currentTimeMillis() - context.getStartTimeMillis(),
                        context.getClientIp(), context.getTraceId());
            } else {
                String method = exchange.getRequest().getMethod() != null
                        ? exchange.getRequest().getMethod().name()
                        : "UNKNOWN";
                String path = exchange.getRequest().getPath().value();
                String ip = ReactiveAddressResolver.resolve(exchange.getRequest());
                LogUtils.interfaceLog("ACCESS {} {} status={} ip={} traceId={}", method, path, status, ip, "");
            }
        }));
    }

}
