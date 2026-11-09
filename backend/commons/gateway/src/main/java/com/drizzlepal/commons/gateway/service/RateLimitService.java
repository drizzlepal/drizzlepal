package com.drizzlepal.commons.gateway.service;

import java.util.List;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;

/**
 * 基于 Redis ZSet 滑动窗口的限流服务。
 *
 * <p>
 * 每个限流 key 维护一个窗口内的请求时间戳集合，通过一段 Lua 脚本原子完成「清理过期成员 → 校验计数 →
 * 写入本次请求」三步，避免并发下的计数竞态。
 * </p>
 */
public class RateLimitService {

    /** Redis key 前缀。 */
    public static final String KEY_PREFIX = "gateway:rl";

    /**
     * Redis 滑动窗口限流的 Lua 脚本，原子完成清理过期成员、校验计数、写入本次请求三步。
     */
    private static final String LUA_SCRIPT = """
            local key = KEYS[1]
            local now = tonumber(ARGV[1])
            local windowMillis = tonumber(ARGV[2])
            local limit = tonumber(ARGV[3])
            redis.call('zremrangebyscore', key, 0, now - windowMillis)
            local count = redis.call('zcard', key)
            if count >= limit then
                redis.call('expire', key, math.ceil(windowMillis / 1000))
                return 0
            end
            redis.call('zadd', key, now, now .. ':' .. math.random(0, 2147483647))
            redis.call('expire', key, math.ceil(windowMillis / 1000))
            return 1
            """;

    /**
     * Redis 连接模板，用于执行限流 Lua 脚本与 key 的增删操作。
     */
    private final StringRedisTemplate redis;

    /**
     * 编译后的 Redis 脚本对象，绑定 LUA_SCRIPT 并将返回值解析为 Long。
     */
    private final RedisScript<Long> script = new DefaultRedisScript<>(LUA_SCRIPT, Long.class);

    /** 构造限流服务。 */
    public RateLimitService(StringRedisTemplate redis) {
        this.redis = redis;
    }

    /**
     * 尝试在窗口内占一个请求配额。
     *
     * @param key
     *        限流 key（已含前缀，如 {@code gateway:rl:ip:127.0.0.1}）
     * @param limit
     *        窗口内允许的最大请求数
     * @param windowSeconds
     *        滑动窗口长度（秒）
     * @return {@code true} 放行，{@code false} 拒绝
     */
    public boolean tryAcquire(String key, long limit, long windowSeconds) {
        long now = System.currentTimeMillis();
        Long result = redis.execute(script, List.of(key), String.valueOf(now), String.valueOf(windowSeconds * 1000),
                String.valueOf(limit));
        return Long.valueOf(1).equals(result);
    }

    /** 清空指定限流 key（测试/运维用）。 */
    public void reset(String key) {
        redis.delete(key);
    }

    /** 构造带前缀的限流 key。 */
    public String buildKey(String dimension) {
        return KEY_PREFIX + ":" + dimension;
    }

}
