package com.drizzlepal.commons.cache.spring;

import java.util.Comparator;
import java.util.List;

import org.springframework.beans.factory.InitializingBean;

import com.drizzlepal.commons.cache.api.CacheManager;
import com.drizzlepal.commons.cache.api.CacheWarmer;

/**
 * 缓存预热执行器：缓存管理器就绪后，按 {@link CacheWarmer#order()} 升序调用
 * 使用方注册的全部预热实现，完成所需缓存的初始化加载。
 */
public class CacheWarmersInitializer implements InitializingBean {

    /**
     * 缓存管理器，用于获取待预热的缓存实例。
     */
    private final CacheManager cacheManager;

    /**
     * 预热实现集合，按 order 升序执行。
     */
    private final List<CacheWarmer> warmers;

    /**
     * 构造缓存预热执行器。
     *
     * @param cacheManager
     *        缓存管理器
     * @param warmers
     *        预热实现集合
     */
    public CacheWarmersInitializer(CacheManager cacheManager, List<CacheWarmer> warmers) {
        this.cacheManager = cacheManager;
        this.warmers = warmers;
    }

    @Override
    public void afterPropertiesSet() {
        warm(cacheManager, warmers);
    }

    /**
     * 执行缓存预热：按 order 升序调用预热实现。
     *
     * @param cacheManager
     *        缓存管理器
     * @param warmers
     *        预热实现集合
     */
    static void warm(CacheManager cacheManager, List<CacheWarmer> warmers) {
        for (CacheWarmer warmer : warmers.stream().sorted(Comparator.comparingInt(CacheWarmer::order)).toList()) {
            warmer.warm(cacheManager.getCache(warmer.cacheName()));
        }
    }

}
