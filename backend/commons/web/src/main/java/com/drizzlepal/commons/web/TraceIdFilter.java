package com.drizzlepal.commons.web;

import java.io.IOException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.MDC;

import com.drizzlepal.commons.logging.LogContext;
import com.drizzlepal.commons.logging.TraceId;
import com.drizzlepal.commons.security.TokenContext;

public class TraceIdFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        String incoming = null;
        if (request instanceof HttpServletRequest httpRequest) {
            incoming = httpRequest.getHeader(TraceId.HTTP_HEADER);
            String clientIp = resolveClientIp(httpRequest);
            if (!clientIp.isBlank()) {
                LogContext.setRemoteClientIp(clientIp);
            }
        }
        String traceId = TraceId.getOrCreate(incoming);
        if (response instanceof HttpServletResponse httpResponse) {
            httpResponse.setHeader(TraceId.HTTP_HEADER, traceId);
        }
        try {
            chain.doFilter(request, response);
        } finally {
            TraceId.clear();
            MDC.remove(LogContext.REMOTE_CLIENT_IP);
            // 令牌载荷是线程级缓存，Tomcat 会复用工作线程；若不清理，下一个未认证
            // 请求会命中同一线程残留的令牌，造成越权。必须随请求结束一并清理。
            TokenContext.clear();
        }
    }

    /**
     * 解析客户端 IP：优先 X-Forwarded-For 第一跳，其次 X-Real-IP，最后回落远程地址。
     *
     * @param request HTTP 请求
     * @return 客户端 IP，无法解析时返回空字符串
     */
    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            int comma = forwarded.indexOf(',');
            String first = (comma >= 0 ? forwarded.substring(0, comma) : forwarded).trim();
            if (!first.isBlank()) {
                return first;
            }
        }
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }
        String remoteAddr = request.getRemoteAddr();
        return remoteAddr != null ? remoteAddr.trim() : "";
    }

}
