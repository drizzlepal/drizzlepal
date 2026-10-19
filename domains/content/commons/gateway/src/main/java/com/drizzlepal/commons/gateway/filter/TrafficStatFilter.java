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
import com.drizzlepal.commons.gateway.service.TrafficStatisticsService;

/**
 * 流量统计过滤器：请求结束后按「方法/路径/状态码」上报到 {@link TrafficStatisticsService}。 方法/路径优先取用
 * {@link GatewayRequestContext}，无上下文时回退到请求对象。
 */
public class TrafficStatFilter implements Filter {

    private final TrafficStatisticsService statisticsService;

    public TrafficStatFilter(TrafficStatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        try {
            chain.doFilter(request, response);
        } finally {
            if (request instanceof HttpServletRequest httpRequest) {
                GatewayRequestContext context = GatewayRequestContext.current();
                int status = response instanceof HttpServletResponse httpResponse ? httpResponse.getStatus() : 0;
                if (context != null) {
                    statisticsService.record(context.getMethod(), context.getPath(), status);
                } else {
                    statisticsService.record(httpRequest.getMethod(), httpRequest.getRequestURI(), status);
                }
            }
        }
    }

}
