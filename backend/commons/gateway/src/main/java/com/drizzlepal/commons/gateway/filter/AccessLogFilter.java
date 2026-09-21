package com.drizzlepal.commons.gateway.filter;

import java.io.IOException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.drizzlepal.commons.gateway.context.GatewayRequestContext;
import com.drizzlepal.commons.gateway.util.RemoteAddressResolver;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.logging.TraceId;

/**
 * 接口访问日志过滤器：在请求入口统一记录 method/uri/status/耗时/客户端 IP/traceId， 落在
 * {@code interface.log}（带 INTERFACE Marker），供请求级观测使用。请求信息优先 取用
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
                int status = response instanceof HttpServletResponse httpResponse ? httpResponse.getStatus() : 0;
                if (context != null) {
                    LogUtils.interfaceLog("ACCESS {} {} status={} cost={}ms ip={} traceId={}", context.getMethod(),
                            context.getPath(), status, System.currentTimeMillis() - context.getStartTimeMillis(),
                            context.getClientIp(), context.getTraceId());
                } else {
                    LogUtils.interfaceLog("ACCESS {} {} status={} cost={}ms ip={} traceId={}", httpRequest.getMethod(),
                            httpRequest.getRequestURI(), status, System.currentTimeMillis() - start,
                            RemoteAddressResolver.resolve(httpRequest), TraceId.get());
                }
            }
        }
    }

}
