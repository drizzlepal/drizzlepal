package com.drizzlepal.commons.gateway.reactive;

import java.util.Optional;

import org.springframework.web.server.ServerWebExchange;

import com.drizzlepal.commons.gateway.context.GatewayRequestContext;

/**
 * Reactive 场景下请求上下文与 {@link ServerWebExchange} 的桥接工具。
 *
 * <p>
 * 上下文通过 {@link #put} 存入 exchange 的 attributes map，由 Reactive 过滤器通过
 * {@link #from} 读取，无需 ThreadLocal。
 * </p>
 */
public final class GatewayExchangeContext {

    /** exchange attribute 中存储请求上下文的 key。 */
    public static final String ATTRIBUTE_KEY = GatewayRequestContext.class.getName();

    private GatewayExchangeContext() {}

    /** 将请求上下文存入 exchange attributes。 */
    public static void put(ServerWebExchange exchange, GatewayRequestContext context) {
        exchange.getAttributes().put(ATTRIBUTE_KEY, context);
    }

    /** 从 exchange attributes 读取请求上下文，未设置时返回 {@code empty}。 */
    public static Optional<GatewayRequestContext> from(ServerWebExchange exchange) {
        return Optional.ofNullable(exchange.getAttribute(ATTRIBUTE_KEY));
    }

}
