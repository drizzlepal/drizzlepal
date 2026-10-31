package com.drizzlepal.commons.cache.api;

/**
 * 缓存预热接口（SPI）：使用方实现本接口并注册为 Spring Bean， 自动装配在创建 {@link CacheManager}
 * 后会自动调用，完成所需缓存的初始化加载。
 * <p>
 * 预热实现内可使用 {@link Cache#get(String, Class, java.util.function.Supplier)} 回填或
 * {@link Cache#put(String, Object, java.time.Duration)} 直接写入。
 * </p>
 */
public interface CacheWarmer {

    /**
     * 要预热的缓存区域名。
     *
     * @return 缓存区域名
     */
    String cacheName();

    /**
     * 预热动作：向缓存写入初始化数据。
     *
     * @param cache
     *        由缓存管理器按 {@link #cacheName()} 提供的缓存实例
     */
    void warm(Cache cache);

    /**
     * 预热顺序（小者先执行）。
     *
     * @return 顺序值，默认 0
     */
    default int order() {
        return 0;
    }

}
