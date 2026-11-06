package com.drizzlepal.commons.cache.redis;

import java.time.Duration;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 远程缓存规格。
 */
@Data
@NoArgsConstructor
public class RedisCacheConfig {

    /** 默认 key 前缀。 */
    public static final String DEFAULT_KEY_PREFIX = "cache:";

    /** 缓存区域名。 */
    private String name;

    /** Redis key 前缀（最终 key = prefix + name + ":" + key）。 */
    private String keyPrefix;

    /** 默认过期时长（null 表示不过期）。 */
    private Duration defaultTtl;

    /**
     * 构造远程缓存规格，keyPrefix 为空时取默认值。
     *
     * @param name
     *        缓存区域名
     * @param keyPrefix
     *        Redis key 前缀
     * @param defaultTtl
     *        默认过期时长
     */
    public RedisCacheConfig(String name, String keyPrefix, Duration defaultTtl) {
        this.name = name;
        if (keyPrefix == null || keyPrefix.isBlank()) {
            keyPrefix = DEFAULT_KEY_PREFIX;
        }
        this.keyPrefix = keyPrefix;
        this.defaultTtl = defaultTtl;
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
