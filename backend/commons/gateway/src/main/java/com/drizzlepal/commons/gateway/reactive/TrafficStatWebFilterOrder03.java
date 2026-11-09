package com.drizzlepal.commons.gateway.reactive;

import org.springframework.core.Ordered;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;

import com.drizzlepal.commons.gateway.service.ReactiveTrafficStatisticsService;
import com.drizzlepal.commons.logging.LogUtils;

import reactor.core.publisher.Mono;
import reactor.core.publisher.SignalType;

/**
 * Reactive 流量统计 WebFilter：请求结束后按「方法/路径/状态码」上报到
 * {@link ReactiveTrafficStatisticsService}。方法/路径优先取用
 * {@link GatewayRequestContext}，无上下文时回退到 exchange 请求对象。
 */
public class TrafficStatWebFilterOrder03 implements WebFilter, Ordered {

    /**
     * Reactive 流量统计服务，用于将请求的方法/路径/状态码上报到 Redis 计数。
     */
    private final ReactiveTrafficStatisticsService statisticsService;

    /** 构造 Reactive 流量统计过滤器。 */
    public TrafficStatWebFilterOrder03(ReactiveTrafficStatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 20;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        return chain.filter(exchange).doFinally(signal -> {
            // 这里不会处理 Context 同步到 MDC因此直接通过exchange获取
            HttpStatusCode sc = exchange.getResponse().getStatusCode();
            int status = sc != null ? sc.value() : (signal == SignalType.ON_ERROR ? 500 : 200);
            statisticsService
                    .record(exchange.getRequest().getMethod().name(), exchange.getRequest().getPath().value(), status)
                    .doOnError(e -> LogUtils.warn("traffic stat record failed", e)).onErrorResume(e -> Mono.empty())
                    .subscribe();
        });
    }

}
