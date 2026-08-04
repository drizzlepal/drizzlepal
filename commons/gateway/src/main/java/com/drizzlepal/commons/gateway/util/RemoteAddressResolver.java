package com.drizzlepal.commons.gateway.util;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 客户端 IP 解析工具：优先取 {@code X-Forwarded-For} 首个地址（反向代理场景）， 否则回退到
 * {@code remoteAddr}。
 */
public final class RemoteAddressResolver {

    private RemoteAddressResolver() {}

    /** 解析请求来源客户端 IP。 */
    public static String resolve(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            int comma = forwarded.indexOf(',');
            return (comma > 0 ? forwarded.substring(0, comma) : forwarded).trim();
        }
        return request.getRemoteAddr();
    }

}
