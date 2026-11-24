package com.drizzlepal.commons.gateway.spring;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.StringRedisTemplate;

import com.drizzlepal.commons.gateway.config.GatewayProperties;
import com.drizzlepal.commons.gateway.filter.AccessLogFilterOrder02;
import com.drizzlepal.commons.gateway.filter.RateLimitFilterOrder04;
import com.drizzlepal.commons.gateway.filter.RequestContextFilterOrder01;
import com.drizzlepal.commons.gateway.filter.TrafficStatFilterOrder03;
import com.drizzlepal.commons.gateway.service.RateLimitService;
import com.drizzlepal.commons.gateway.service.TrafficStatisticsService;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * 网关横切能力自动装配（MVC Servlet 运行时）：
 * <ul>
 * <li>{@code drizzlepal.gateway.enabled=false} 关闭整链；</li>
 * <li>请求上下文过滤器 {@code requestContextFilter} 作为最外层恒注册；</li>
 * <li>接口日志默认开启，不依赖 Redis；</li>
 * <li>流量统计与限流需显式开启且存在 {@link StringRedisTemplate} 才注册。</li>
 * </ul>
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass(name = "jakarta.servlet.Filter")
@ConditionalOnProperty(prefix = "drizzlepal.gateway", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(GatewayProperties.class)
public class GatewayMvcAutoConfiguration {

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE + 1)
    public RequestContextFilterOrder01 requestContextFilter() {
        return new RequestContextFilterOrder01();
    }

    @Bean
    @ConditionalOnProperty(prefix = "drizzlepal.gateway", name = "access-log", havingValue = "true",
            matchIfMissing = true)
    @Order(Ordered.HIGHEST_PRECEDENCE + 10)
    public AccessLogFilterOrder02 accessLogFilter(GatewayProperties gatewayProperties) {
        return new AccessLogFilterOrder02(gatewayProperties);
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
    public TrafficStatFilterOrder03 trafficStatFilter(TrafficStatisticsService statisticsService) {
        return new TrafficStatFilterOrder03(statisticsService);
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
    public RateLimitFilterOrder04 rateLimitFilter(RateLimitService rateLimitService, GatewayProperties properties,
            ObjectMapper objectMapper) {
        return new RateLimitFilterOrder04(rateLimitService, properties.getRateLimit(), objectMapper);
    }

}
