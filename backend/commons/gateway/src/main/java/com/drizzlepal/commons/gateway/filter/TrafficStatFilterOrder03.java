package com.drizzlepal.commons.gateway.filter;

import java.io.IOException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.drizzlepal.commons.gateway.service.TrafficStatisticsService;
import com.drizzlepal.commons.logging.LogContext;

/**
 * 流量统计过滤器：请求结束后按「方法/路径/状态码」上报到 {@link TrafficStatisticsService}。 方法/路径优先取用
 * {@link GatewayRequestContext}，无上下文时回退到请求对象。
 */
public class TrafficStatFilterOrder03 implements Filter {

    /**
     * 流量统计服务，用于将请求的方法/路径/状态码上报到 Redis 计数。
     */
    private final TrafficStatisticsService statisticsService;

    /** 构造流量统计过滤器。 */
    public TrafficStatFilterOrder03(TrafficStatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        try {
            chain.doFilter(request, response);
        } finally {
            if (response instanceof HttpServletResponse httpResponse
                    && request instanceof HttpServletRequest httpRequest) {
                LogContext.setHttpStatus(httpResponse.getStatus());
                statisticsService.record(LogContext.getHttpMethod().orElseGet(() -> httpRequest.getMethod()),
                        LogContext.getHttpPath().orElseGet(() -> httpRequest.getRequestURI()),
                        LogContext.getHttpStatus().orElse(httpResponse.getStatus()));
            }
        }
    }

}
