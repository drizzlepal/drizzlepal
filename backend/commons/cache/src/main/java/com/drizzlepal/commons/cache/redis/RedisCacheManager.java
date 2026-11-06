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

    private final RedisTemplate<String, byte[]> redisTemplate;

    private final RedisCacheConfig defaultConfig;

    private final Map<String, RedisCacheConfig> specs;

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
