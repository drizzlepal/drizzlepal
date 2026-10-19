package com.drizzlepal.commons.gateway.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.springframework.data.redis.core.ReactiveStringRedisTemplate;

import reactor.core.publisher.Mono;

/**
 * Reactive 流量统计服务：按分钟对「HTTP 方法 + 路径 + 状态码」做 Redis Hash 计数。
 */
public class ReactiveTrafficStatisticsService {

    private static final DateTimeFormatter MINUTE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmm");

    private final ReactiveStringRedisTemplate redis;

    public ReactiveTrafficStatisticsService(ReactiveStringRedisTemplate redis) {
        this.redis = redis;
    }

    /** 记录一次请求计数，返回 {@code Mono} 表示异步完成。 */
    public Mono<Long> record(String method, String path, int status) {
        String minute = LocalDateTime.now().format(MINUTE_FORMAT);
        String field = method + " " + path + " " + status;
        String key = TrafficStatisticsService.KEY_PREFIX + ":" + minute;
        return redis.opsForHash().increment(key, field, 1)
                .flatMap(r -> redis.expire(key, Duration.ofHours(2)).thenReturn(r));
    }

}
