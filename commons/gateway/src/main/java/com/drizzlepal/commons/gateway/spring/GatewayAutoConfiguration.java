package com.drizzlepal.commons.gateway.spring;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.StringRedisTemplate;

import com.drizzlepal.commons.gateway.config.GatewayProperties;
import com.drizzlepal.commons.gateway.filter.AccessLogFilter;
import com.drizzlepal.commons.gateway.filter.RateLimitFilter;
import com.drizzlepal.commons.gateway.filter.RequestContextFilter;
import com.drizzlepal.commons.gateway.filter.TrafficStatFilter;
import com.drizzlepal.commons.gateway.service.RateLimitService;
import com.drizzlepal.commons.gateway.service.TrafficStatisticsService;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * 网关横切能力自动装配：
 * <ul>
 * <li>{@code drizzlepal.gateway.enabled=false} 关闭整链；</li>
 * <li>请求上下文过滤器 {@code requestContextFilter} 作为最外层恒注册，为后续过滤器绑定
 * {@link com.drizzlepal.commons.gateway.context.GatewayRequestContext}；</li>
 * <li>接口日志默认开启，不依赖 Redis；</li>
 * <li>流量统计（{@code drizzlepal.gateway.statistics=true}）与限流
 * （{@code drizzlepal.gateway.rate-limit.enabled=true}）需显式开启且存在
 * {@link StringRedisTemplate} Bean 才注册。</li>
 * </ul>
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnProperty(prefix = "drizzlepal.gateway", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(GatewayProperties.class)
public class GatewayAutoConfiguration {

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE + 1)
    public RequestContextFilter requestContextFilter() {
        return new RequestContextFilter();
    }

    @Bean
    @ConditionalOnProperty(prefix = "drizzlepal.gateway", name = "access-log", havingValue = "true",
            matchIfMissing = true)
    @Order(Ordered.HIGHEST_PRECEDENCE + 10)
    public AccessLogFilter accessLogFilter() {
        return new AccessLogFilter();
    }

    @Bean
    @ConditionalOnBean(StringRedisTemplate.class)
    @ConditionalOnProperty(prefix = "drizzlepal.gateway", name = "statistics", havingValue = "true")
    public TrafficStatisticsService trafficStatisticsService(StringRedisTemplate redis) {
        return new TrafficStatisticsService(redis);
    }

    @Bean
    @ConditionalOnBean(TrafficStatisticsService.class)
    @ConditionalOnProperty(prefix = "drizzlepal.gateway", name = "statistics", havingValue = "true")
    @Order(Ordered.HIGHEST_PRECEDENCE + 20)
    public TrafficStatFilter trafficStatFilter(TrafficStatisticsService statisticsService) {
        return new TrafficStatFilter(statisticsService);
    }

    @Bean
    @ConditionalOnBean(StringRedisTemplate.class)
    @ConditionalOnProperty(prefix = "drizzlepal.gateway.rate-limit", name = "enabled", havingValue = "true")
    public RateLimitService rateLimitService(StringRedisTemplate redis) {
        return new RateLimitService(redis);
    }

    @Bean
    @ConditionalOnBean(RateLimitService.class)
    @ConditionalOnProperty(prefix = "drizzlepal.gateway.rate-limit", name = "enabled", havingValue = "true")
    @Order(Ordered.HIGHEST_PRECEDENCE + 30)
    public RateLimitFilter rateLimitFilter(RateLimitService rateLimitService, GatewayProperties properties,
            ObjectMapper objectMapper) {
        return new RateLimitFilter(rateLimitService, properties.getRateLimit(), objectMapper);
    }

}
