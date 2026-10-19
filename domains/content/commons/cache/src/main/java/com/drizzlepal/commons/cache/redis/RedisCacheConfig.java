package com.drizzlepal.commons.cache.redis;

import java.time.Duration;

/**
 * 远程缓存规格。
 *
 * @param name
 *        缓存区域名
 * @param keyPrefix
 *        Redis key 前缀（最终 key = prefix + name + ":" + key）
 * @param defaultTtl
 *        默认过期时长（null 表示不过期）
 */
public record RedisCacheConfig(String name, String keyPrefix, Duration defaultTtl) {

    /** 默认 key 前缀。 */
    public static final String DEFAULT_KEY_PREFIX = "cache:";

    /**
     * 构造远程缓存规格。
     */
    public RedisCacheConfig {
        if (keyPrefix == null || keyPrefix.isBlank()) {
            keyPrefix = DEFAULT_KEY_PREFIX;
        }
    }

    /**
     * 默认规格。
     *
     * @param name
     *        缓存区域名
     * @return 默认配置实例
     */
    public static RedisCacheConfig ofDefault(String name) {
        return new RedisCacheConfig(name, DEFAULT_KEY_PREFIX, null);
    }

    /**
     * 计算完整 Redis key。
     *
     * @param key
     *        缓存键
     * @return 完整 key
     */
    public String fullKey(String key) {
        return keyPrefix + name + ":" + key;
    }

}
