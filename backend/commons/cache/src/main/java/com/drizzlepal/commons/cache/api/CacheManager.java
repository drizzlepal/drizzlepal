package com.drizzlepal.commons.cache.api;

import java.util.Collection;

/**
 * 缓存管理器：按区域名创建/获取缓存实例。
 * <p>
 * 同名缓存实例在管理器生命周期内复用；不存在时按配置的默认规格创建。
 * </p>
 */
public interface CacheManager {

    /**
     * 获取或创建缓存实例。
     *
     * @param name
     *        缓存区域名
     * @return 缓存实例
     */
    Cache getCache(String name);

    /**
     * 已创建的缓存区域名集合。
     *
     * @return 区域名集合
     */
    Collection<String> cacheNames();

}
