package com.drizzlepal.commons.gateway.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.springframework.data.redis.core.StringRedisTemplate;

/**
 * 流量统计服务：按分钟对「HTTP 方法 + 路径 + 状态码」做 Redis Hash 计数， 供管理端/观测侧聚合展示。窗口键带 2
 * 小时过期，避免长期堆积。
 */
public class TrafficStatisticsService {

    /** Redis key 前缀。 */
    public static final String KEY_PREFIX = "gateway:stat";

    /**
     * 分钟粒度的时间格式化器，用于生成 Redis 流量统计 key 的时间桶。
     */
    private static final DateTimeFormatter MINUTE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmm");

    /**
     * Redis 连接模板，用于执行 Hash 计数与 key 过期操作。
     */
    private final StringRedisTemplate redis;

    /** 构造流量统计服务。 */
    public TrafficStatisticsService(StringRedisTemplate redis) {
        this.redis = redis;
    }

    /** 记录一次请求计数（方法/路径/状态码，落当前分钟桶）。 */
    public void record(String method, String path, int status) {
        String minute = LocalDateTime.now().format(MINUTE_FORMAT);
        String field = method + " " + path + " " + status;
        String key = minuteKey(minute);
        redis.opsForHash().increment(key, field, 1);
        redis.expire(key, Duration.ofHours(2));
    }

    /** 读取指定分钟桶的计数（field = "method path status"）。 */
    public long countInMinute(String minute, String field) {
        Object value = redis.opsForHash().get(minuteKey(minute), field);
        return value == null ? 0L : Long.parseLong(value.toString());
    }

    private String minuteKey(String minute) {
        return KEY_PREFIX + ":" + minute;
    }

}
