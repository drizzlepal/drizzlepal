package com.drizzlepal.commons.web;

import java.io.IOException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.drizzlepal.commons.logging.TraceId;
import com.drizzlepal.commons.security.TokenContext;

public class TraceIdFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        String incoming = null;
        if (request instanceof HttpServletRequest httpRequest) {
            incoming = httpRequest.getHeader(TraceId.HTTP_HEADER);
        }
        String traceId = TraceId.getOrCreate(incoming);
        if (response instanceof HttpServletResponse httpResponse) {
            httpResponse.setHeader(TraceId.HTTP_HEADER, traceId);
        }
        try {
            chain.doFilter(request, response);
        } finally {
            TraceId.clear();
            // 令牌载荷是线程级缓存，Tomcat 会复用工作线程；若不清理，下一个未认证
            // 请求会命中同一线程残留的令牌，造成越权。必须随请求结束一并清理。
            TokenContext.clear();
        }
    }

}
