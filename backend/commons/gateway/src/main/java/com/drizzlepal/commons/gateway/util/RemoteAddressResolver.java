package com.drizzlepal.commons.gateway.util;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.server.reactive.ServerHttpRequest;

import com.drizzlepal.commons.gateway.config.SpecHeaders;

/**
 * 客户端 IP 解析工具：优先取 {@code X-Forwarded-For} 首个地址（反向代理场景）， 否则回退到
 * {@code remoteAddr} / {@code remoteAddress}。
 */
public final class RemoteAddressResolver {

    private RemoteAddressResolver() {}

    /** 从 Servlet 请求解析客户端 IP。 */
    public static String resolve(HttpServletRequest request) {
        return parseForwarded(request.getHeader(SpecHeaders.CLIENT_IP), request.getHeader("X-Real-IP"),
                request.getRemoteAddr());
    }

    /** 从 WebFlux 请求解析客户端 IP。 */
    public static String resolve(ServerHttpRequest request) {
        String forwarded = request.getHeaders().getFirst(SpecHeaders.CLIENT_IP);
        String realIp = request.getHeaders().getFirst("X-Real-IP");
        String fallback = request.getRemoteAddress() != null ? request.getRemoteAddress().getAddress().getHostAddress()
                : "";
        return parseForwarded(forwarded, realIp, fallback);
    }

    private static String parseForwarded(String forwarded, String realIp, String fallback) {
        if (forwarded != null && !forwarded.isBlank()) {
            int comma = forwarded.indexOf(',');
            String first = (comma >= 0 ? forwarded.substring(0, comma) : forwarded).trim();
            if (!first.isBlank()) {
                return first;
            }
        }
        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }
        return fallback;
    }

}
