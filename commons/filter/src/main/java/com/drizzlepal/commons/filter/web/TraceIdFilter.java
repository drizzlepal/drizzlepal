package com.drizzlepal.commons.filter.web;

import java.io.IOException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.drizzlepal.commons.logging.TraceId;

/**
 * 链路追踪过滤器：为每个 HTTP 请求建立 traceId 并写入 MDC，响应头回写该 traceId 便于链路上游关联。
 */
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
        }
    }

}
