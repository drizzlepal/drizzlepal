package com.drizzlepal.commons.gateway.reactive;

import org.springframework.core.Ordered;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;

import com.drizzlepal.commons.gateway.context.GatewayRequestContext;
import com.drizzlepal.commons.gateway.service.ReactiveTrafficStatisticsService;

import reactor.core.publisher.Mono;

/**
 * Reactive 流量统计 WebFilter：请求结束后按「方法/路径/状态码」上报到
 * {@link ReactiveTrafficStatisticsService}。方法/路径优先取用
 * {@link GatewayRequestContext}，无上下文时回退到 exchange 请求对象。
 */
public class TrafficStatWebFilter implements WebFilter, Ordered {

    private final ReactiveTrafficStatisticsService statisticsService;

    public TrafficStatWebFilter(ReactiveTrafficStatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 20;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        return chain.filter(exchange).then(Mono.fromRunnable(() -> {
            GatewayRequestContext context = GatewayExchangeContext.from(exchange).orElse(null);
            int status = exchange.getResponse().getStatusCode() != null
                    ? exchange.getResponse().getStatusCode().value()
                    : 0;
            String method;
            String path;
            if (context != null) {
                method = context.getMethod();
                path = context.getPath();
            } else {
                method = exchange.getRequest().getMethod() != null
                        ? exchange.getRequest().getMethod().name()
                        : "UNKNOWN";
                path = exchange.getRequest().getPath().value();
            }
            statisticsService.record(method, path, status).subscribe();
        }));
    }

}
