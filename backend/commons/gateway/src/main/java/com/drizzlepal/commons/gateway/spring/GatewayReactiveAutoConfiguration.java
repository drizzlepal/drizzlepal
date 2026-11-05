package com.drizzlepal.commons.gateway.spring;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import com.drizzlepal.commons.gateway.config.GatewayProperties;
import com.drizzlepal.commons.gateway.reactive.AccessLogFilterOrder02;
import com.drizzlepal.commons.gateway.reactive.RateLimitWebFilterOrder04;
import com.drizzlepal.commons.gateway.reactive.RequestContextWebFilterOrder01;
import com.drizzlepal.commons.gateway.reactive.TrafficStatWebFilterOrder03;
import com.drizzlepal.commons.gateway.service.ReactiveRateLimitService;
import com.drizzlepal.commons.gateway.service.ReactiveTrafficStatisticsService;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.data.redis.core.ReactiveStringRedisTemplate;

/**
 * 网关横切能力自动装配（Reactive WebFlux 运行时）：
 * <ul>
 * <li>{@code drizzlepal.gateway.enabled=false} 关闭整链；</li>
 * <li>请求上下文 {@code RequestContextWebFilter} 恒注册；</li>
 * <li>接口日志默认开启，不依赖 Redis；</li>
 * <li>流量统计与限流需显式开启且存在 {@link ReactiveStringRedisTemplate} 才注册。</li>
 * </ul>
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
@ConditionalOnProperty(prefix = "drizzlepal.gateway", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(GatewayProperties.class)
public class GatewayReactiveAutoConfiguration {

    @Bean
    public RequestContextWebFilterOrder01 requestContextWebFilter() {
        return new RequestContextWebFilterOrder01();
    }

    @Bean
    @ConditionalOnProperty(prefix = "drizzlepal.gateway", name = "access-log", havingValue = "true",
            matchIfMissing = true)
    public AccessLogFilterOrder02 accessLogWebFilter() {
        return new AccessLogFilterOrder02();
    }

    @Bean
    @ConditionalOnBean(ReactiveStringRedisTemplate.class)
    @ConditionalOnProperty(prefix = "drizzlepal.gateway.statistics", name = "enabled", havingValue = "true")
    public ReactiveTrafficStatisticsService reactiveTrafficStatisticsService(ReactiveStringRedisTemplate redis) {
        return new ReactiveTrafficStatisticsService(redis);
    }

    @Bean
    @ConditionalOnBean(ReactiveTrafficStatisticsService.class)
    @ConditionalOnProperty(prefix = "drizzlepal.gateway.statistics", name = "enabled", havingValue = "true")
    public TrafficStatWebFilterOrder03 trafficStatWebFilter(ReactiveTrafficStatisticsService statisticsService) {
        return new TrafficStatWebFilterOrder03(statisticsService);
    }

    @Bean
    @ConditionalOnBean(ReactiveStringRedisTemplate.class)
    @ConditionalOnProperty(prefix = "drizzlepal.gateway.rate-limit", name = "enabled", havingValue = "true")
    public ReactiveRateLimitService reactiveRateLimitService(ReactiveStringRedisTemplate redis) {
        return new ReactiveRateLimitService(redis);
    }

    @Bean
    @ConditionalOnBean(ReactiveRateLimitService.class)
    @ConditionalOnProperty(prefix = "drizzlepal.gateway.rate-limit", name = "enabled", havingValue = "true")
    public RateLimitWebFilterOrder04 rateLimitWebFilter(ReactiveRateLimitService rateLimitService,
            GatewayProperties properties, ObjectMapper objectMapper) {
        return new RateLimitWebFilterOrder04(rateLimitService, properties.getRateLimit(), objectMapper);
    }

}
