package com.drizzlepal.commons.cache.local;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import com.drizzlepal.commons.cache.api.Cache;
import com.drizzlepal.commons.cache.api.CacheManager;

/**
 * 本地缓存管理器：按区域名创建并复用 {@link LocalCache} 实例。
 */
public class LocalCacheManager implements CacheManager {

    /**
     * 默认缓存规格，未命中自定义规格的区域时使用。
     */
    private final LocalCacheConfig defaultConfig;

    /**
     * 按区域名覆盖的缓存规格映射，key 为区域名。
     */
    private final Map<String, LocalCacheConfig> specs;

    /**
     * 按区域名缓存的 LocalCache 实例池，用于复用已创建的缓存。
     */
    private final ConcurrentMap<String, LocalCache> caches = new ConcurrentHashMap<>();

    /**
     * 构造本地缓存管理器。
     *
     * @param defaultConfig
     *        默认规格（未命中自定义规格时使用）
     * @param specs
     *        按区域名覆盖的规格（可为 null）
     */
    public LocalCacheManager(LocalCacheConfig defaultConfig, Map<String, LocalCacheConfig> specs) {
        this.defaultConfig = defaultConfig;
        this.specs = specs == null ? Map.of() : specs;
    }

    @Override
    public Cache getCache(String name) {
        return caches.computeIfAbsent(name,
                cacheName -> new LocalCache(specs.getOrDefault(cacheName,
                        defaultConfig == null
                                ? LocalCacheConfig.ofDefault(cacheName)
                                : new LocalCacheConfig(cacheName, defaultConfig.getCapacity(),
                                        defaultConfig.getExpireAfterWrite(), defaultConfig.getExpireAfterAccess(),
                                        defaultConfig.getPolicy()))));
    }

    @Override
    public Collection<String> cacheNames() {
        return caches.keySet();
    }

}
