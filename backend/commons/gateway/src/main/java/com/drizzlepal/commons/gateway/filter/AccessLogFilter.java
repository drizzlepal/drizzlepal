package com.drizzlepal.commons.gateway.filter;

import java.io.IOException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;

import com.drizzlepal.commons.gateway.context.GatewayRequestContext;
import com.drizzlepal.commons.gateway.util.GatewayLogUtils;

/**
 * 接口访问日志过滤器：在请求入口统一记录 method/uri/status/耗时/客户端 IP/traceId， 落在
 * {@code trace.log}（带 TRACE Marker），供请求级观测使用。请求信息优先 取用
 * {@link GatewayRequestContext}（由最外层 RequestContextFilter 提供），
 * 无上下文时回退到直接从请求对象解析。
 */
public class AccessLogFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        long start = System.currentTimeMillis();
        try {
            chain.doFilter(request, response);
        } finally {
            if (request instanceof HttpServletRequest httpRequest) {
                GatewayRequestContext context = GatewayRequestContext.current();
                if (context != null) {
                    GatewayLogUtils.trace(response, context);
                } else {
                    GatewayLogUtils.trace(httpRequest, response, start);
                }
            }
        }
    }

}
