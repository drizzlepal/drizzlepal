package com.drizzlepal.commons.gateway.util;

import org.springframework.web.server.ServerWebExchange;

import com.drizzlepal.commons.gateway.context.GatewayRequestContext;
import com.drizzlepal.commons.gateway.reactive.ReactiveAddressResolver;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.logging.TraceId;

import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class GatewayLogUtils {

    public static void trace(ServerWebExchange exchange, GatewayRequestContext context) {
        int status = exchange.getResponse().getStatusCode() != null ? exchange.getResponse().getStatusCode().value()
                : 0;
        doTraceLog(context.getMethod(), context.getPath(), status,
                System.currentTimeMillis() - context.getStartTimeMillis(), context.getClientIp(), context.getTraceId());
    }

    public static void trace(ServerWebExchange exchange, long start) {
        int status = exchange.getResponse().getStatusCode() != null ? exchange.getResponse().getStatusCode().value()
                : 0;
        String method = exchange.getRequest().getMethod() != null ? exchange.getRequest().getMethod().name()
                : "UNKNOWN";
        doTraceLog(method, exchange.getRequest().getPath().value(), status, System.currentTimeMillis() - start,
                ReactiveAddressResolver.resolve(exchange.getRequest()), TraceId.get());
    }

    public static void trace(ServletResponse response, GatewayRequestContext context) {
        int status = response instanceof HttpServletResponse httpResponse ? httpResponse.getStatus() : 0;
        doTraceLog(context.getMethod(), context.getPath(), status,
                System.currentTimeMillis() - context.getStartTimeMillis(), context.getClientIp(), context.getTraceId());
    }

    public static void trace(HttpServletRequest httpRequest, ServletResponse response, long start) {
        int status = response instanceof HttpServletResponse httpResponse ? httpResponse.getStatus() : 0;
        doTraceLog(httpRequest.getMethod(), httpRequest.getRequestURI(), status, System.currentTimeMillis() - start,
                RemoteAddressResolver.resolve(httpRequest), TraceId.get());
    }

    private static void doTraceLog(String method, String path, int status, long cost, String ip, String traceId) {
        LogUtils.trace(cost, context -> {
            context.setMethod(method);
            context.setPath(path);
            context.setStatus(status);
            context.setClientIp(ip);
            context.setTraceId(traceId);
        });
    }

}
