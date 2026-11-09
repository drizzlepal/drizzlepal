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

    /**
     * 分钟粒度的时间格式化器，用于生成 Redis 流量统计 key 的时间桶。
     */
    private static final DateTimeFormatter MINUTE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmm");

    /**
     * Reactive Redis 连接模板，用于异步执行 Hash 计数与 key 过期操作。
     */
    private final ReactiveStringRedisTemplate redis;

    /** 构造 Reactive 流量统计服务。 */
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
