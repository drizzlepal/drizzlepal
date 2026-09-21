package com.drizzlepal.commons.gateway.reactive;

import org.springframework.http.server.reactive.ServerHttpRequest;

/**
 * Reactive 客户端 IP 解析工具：与 Servlet 版本的
 * {@link com.drizzlepal.commons.gateway.util.RemoteAddressResolver} 逻辑一致， 优先取
 * {@code X-Forwarded-For} 首个地址。
 */
public final class ReactiveAddressResolver {

    private ReactiveAddressResolver() {}

    /** 从 Reactive 请求解析客户端 IP。 */
    public static String resolve(ServerHttpRequest request) {
        String forwarded = request.getHeaders().getFirst("X-Forwarded-For");
        String fallback = request.getRemoteAddress() != null
                ? request.getRemoteAddress().getAddress().getHostAddress()
                : "";
        if (forwarded != null && !forwarded.isBlank()) {
            int comma = forwarded.indexOf(',');
            return (comma > 0 ? forwarded.substring(0, comma) : forwarded).trim();
        }
        return fallback;
    }

}
