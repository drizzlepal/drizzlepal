package com.drizzlepal.commons.gateway.reactive;

import org.springframework.http.server.reactive.ServerHttpRequest;

import com.drizzlepal.commons.gateway.config.SpecHeaders;

/**
 * Reactive 客户端 IP 解析工具：与 Servlet 版本的
 * {@link com.drizzlepal.commons.gateway.util.RemoteAddressResolver} 逻辑一致， 优先取
 * {@code X-Forwarded-For} 首个地址。
 */
public final class ReactiveAddressResolver {

    private ReactiveAddressResolver() {}

    /** 从 Reactive 请求解析客户端 IP。 */
    public static String resolve(ServerHttpRequest request) {
        String forwarded = request.getHeaders().getFirst(SpecHeaders.CLIENT_IP);
        String fallback = request.getRemoteAddress() != null ? request.getRemoteAddress().getAddress().getHostAddress()
                : "";
        if (forwarded != null && !forwarded.isBlank()) {
            int comma = forwarded.indexOf(',');
            String first = (comma >= 0 ? forwarded.substring(0, comma) : forwarded).trim();
            if (!first.isBlank()) {
                return first;
            }
        }
        String realIp = request.getHeaders().getFirst("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }
        return fallback;
    }

}
