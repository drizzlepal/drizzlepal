package com.drizzlepal.commons.cache.redis;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.data.redis.core.RedisTemplate;

import com.drizzlepal.commons.cache.api.Cache;
import com.drizzlepal.commons.cache.api.CacheManager;

/**
 * 远程缓存管理器：按区域名创建并复用 {@link RedisCache} 实例。
 */
public class RedisCacheManager implements CacheManager {

    /**
     * Redis 模板，key 为 String，value 为 byte[]。
     */
    private final RedisTemplate<String, byte[]> redisTemplate;

    /**
     * 默认缓存规格，未命中自定义规格的区域时使用。
     */
    private final RedisCacheConfig defaultConfig;

    /**
     * 按区域名覆盖的缓存规格映射，key 为区域名。
     */
    private final Map<String, RedisCacheConfig> specs;

    /**
     * 按区域名缓存的 RedisCache 实例池，用于复用已创建的缓存。
     */
    private final ConcurrentHashMap<String, RedisCache> caches = new ConcurrentHashMap<>();

    /**
     * 构造远程缓存管理器。
     *
     * @param redisTemplate
     *        Redis 模板（key=String，value=byte[]）
     * @param defaultConfig
     *        默认规格
     * @param specs
     *        按区域名覆盖的规格（可为 null）
     */
    public RedisCacheManager(RedisTemplate<String, byte[]> redisTemplate, RedisCacheConfig defaultConfig,
            Map<String, RedisCacheConfig> specs) {
        this.redisTemplate = redisTemplate;
        this.defaultConfig = defaultConfig;
        this.specs = specs == null ? Map.of() : specs;
    }

    @Override
    public Cache getCache(String name) {
        return caches
                .computeIfAbsent(name,
                        cacheName -> new RedisCache(specs.getOrDefault(cacheName,
                                new RedisCacheConfig(cacheName, defaultConfig.getKeyPrefix(), defaultConfig.getDefaultTtl())),
                                redisTemplate));
    }

    @Override
    public Collection<String> cacheNames() {
        return caches.keySet();
    }

}
