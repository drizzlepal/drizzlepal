package com.drizzlepal.commons.cache.spring;

import com.drizzlepal.commons.cache.api.Cache;
import com.drizzlepal.commons.cache.api.CacheManager;

/**
 * 项目缓存管理器到 Spring Cache SPI 的适配：使 {@code @Cacheable/@CachePut/@CacheEvict}
 * 注解走统一缓存实现。
 */
public class SpringCacheManagerAdapter implements org.springframework.cache.CacheManager {

    /**
     * 被适配的项目缓存管理器，所有缓存操作均委托给它。
     */
    private final CacheManager delegate;

    /**
     * 构造 Spring Cache 适配器。
     *
     * @param delegate 项目缓存管理器
     */
    public SpringCacheManagerAdapter(CacheManager delegate) {
        this.delegate = delegate;
    }

    @Override
    public org.springframework.cache.Cache getCache(String name) {
        return new SpringCacheAdapter(delegate.getCache(name));
    }

    @Override
    public java.util.Collection<String> getCacheNames() {
        return delegate.cacheNames().stream().toList();
    }

    /**
     * 单个区域的 Spring Cache 适配。
     */
    static final class SpringCacheAdapter implements org.springframework.cache.Cache {

        /**
         * 被适配的项目缓存实例，所有缓存操作均委托给它。
         */
        private final Cache delegate;

        private SpringCacheAdapter(Cache delegate) {
            this.delegate = delegate;
        }

        @Override
        public String getName() {
            return delegate.name();
        }

        @Override
        public Object getNativeCache() {
            return delegate;
        }

        @Override
        public ValueWrapper get(Object key) {
            return delegate.get(String.valueOf(key), null).map(value -> (ValueWrapper) () -> value)
                    .orElseGet(() -> null);
        }

        @Override
        public <T> T get(Object key, Class<T> type) {
            return delegate.get(String.valueOf(key), type).orElseGet(() -> null);
        }

        @Override
        public <T> T get(Object key, java.util.concurrent.Callable<T> valueLoader) {
            // miss 时由底层缓存自动尝试刷新（loader 由使用方以函数式接口提供）
            return delegate.get(String.valueOf(key), null, () -> {
                try {
                    return valueLoader.call();
                } catch (Exception ex) {
                    throw new org.springframework.cache.Cache.ValueRetrievalException(key, valueLoader, ex);
                }
            }).orElseGet(() -> null);
        }

        @Override
        public void put(Object key, Object value) {
            if (value == null) {
                delegate.evict(String.valueOf(key));
                return;
            }
            delegate.put(String.valueOf(key), value, null);
        }

        @Override
        public void evict(Object key) {
            delegate.evict(String.valueOf(key));
        }

        @Override
        public boolean evictIfPresent(Object key) {
            boolean present = delegate.get(String.valueOf(key), null).isPresent();
            delegate.evict(String.valueOf(key));
            return present;
        }

        @Override
        public void clear() {
            delegate.clear();
        }

        @Override
        public boolean invalidate() {
            long sizeBefore = delegate.stats().getHitCount() + delegate.stats().getMissCount();
            delegate.clear();
            return sizeBefore > 0;
        }

    }

}
