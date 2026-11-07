package com.drizzlepal.commons.gateway.filter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import com.drizzlepal.commons.gateway.config.GatewayProperties.KeyStrategy;
import com.drizzlepal.commons.gateway.config.GatewayProperties.RateLimit;
import com.drizzlepal.commons.gateway.service.RateLimitService;
import com.drizzlepal.commons.gateway.util.RemoteAddressResolver;
import com.drizzlepal.commons.logging.LogContext;
import com.drizzlepal.commons.logging.TraceId;
import com.drizzlepal.domains.common.domain.exception.ErrorResponse;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * 限流过滤器：按配置维度（IP / IP+路径）对请求做滑动窗口限流，超限直接返回 429 并序列化为统一的
 * {@link ErrorResponse}（code=RATE_LIMITED）。客户端 IP 与 路径优先取用
 * {@link GatewayRequestContext}，无上下文时回退到请求对象。
 */
public class RateLimitFilterOrder04 implements Filter {

    /**
     * 限流服务，执行基于 Redis ZSet 滑动窗口的请求配额判断。
     */
    private final RateLimitService rateLimitService;
    /**
     * 限流配置，包含限制阈值、窗口长度与排除路径等。
     */
    private final RateLimit config;
    /**
     * Jackson 对象映射器，用于将 429 响应体序列化为统一的 ErrorResponse JSON。
     */
    private final ObjectMapper objectMapper;

    /**
     * 构造 Servlet 限流过滤器。
     */
    public RateLimitFilterOrder04(RateLimitService rateLimitService, RateLimit config, ObjectMapper objectMapper) {
        this.rateLimitService = rateLimitService;
        this.config = config;
        this.objectMapper = objectMapper;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (!(request instanceof HttpServletRequest httpRequest)
                || !(response instanceof HttpServletResponse httpResponse)) {
            chain.doFilter(request, response);
            return;
        }
        if (isExcluded()
                || rateLimitService.tryAcquire(resolveKey(httpRequest), config.getLimit(), config.getWindowSeconds())) {
            chain.doFilter(request, response);
            return;
        }
        writeTooManyRequests(httpResponse);
    }

    private String resolveKey(HttpServletRequest request) {
        String ip = LogContext.getRemoteClientIp().orElseGet(() -> RemoteAddressResolver.resolve(request));
        if (config.getKeyStrategy() == KeyStrategy.IP) {
            return rateLimitService.buildKey("ip:" + ip);
        }
        String path = LogContext.getHttpPath().orElseGet(() -> request.getRequestURI());
        return rateLimitService.buildKey("ip:" + ip + ":path:" + path);
    }

    private boolean isExcluded() {
        if (LogContext.getHttpPath().isEmpty()) {
            return false;
        }
        for (String prefix : config.getExcludePaths()) {
            if (LogContext.getHttpPath().get().startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private void writeTooManyRequests(HttpServletResponse response) throws IOException {
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getWriter(),
                new ErrorResponse("RATE_LIMITED", "SYSTEM", "请求过于频繁，请稍后再试", TraceId.get()));
    }

}
