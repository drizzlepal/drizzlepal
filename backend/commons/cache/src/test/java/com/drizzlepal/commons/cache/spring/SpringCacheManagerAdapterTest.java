package com.drizzlepal.commons.cache.spring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.Callable;

import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache.ValueWrapper;

import com.drizzlepal.commons.cache.local.LocalCacheConfig;
import com.drizzlepal.commons.cache.local.LocalCacheManager;
import com.drizzlepal.commons.test.TestIo;

/** Spring Cache 适配器行为测试：@Cacheable/@CacheEvict 底层语义。 */
class SpringCacheManagerAdapterTest {

    @Test
    void shouldAdaptGetPutEvictAndClear() {
        SpringCacheManagerAdapter adapter = new SpringCacheManagerAdapter(
                new LocalCacheManager(LocalCacheConfig.ofDefault("spring"), null));
        org.springframework.cache.Cache cache = adapter.getCache("t");
        assertEquals("t", cache.getName());

        assertNull(cache.get("k"));
        cache.put("k", "v");
        ValueWrapper wrapper = cache.get("k");
        TestIo.output("wrapperValue", wrapper == null ? null : wrapper.get());
        assertEquals("v", wrapper.get());

        cache.evict("k");
        assertNull(cache.get("k"));

        cache.put("k2", 1);
        cache.clear();
        assertNull(cache.get("k2"));
        // clear 只清空区域数据，不注销区域名
        assertTrue(adapter.getCacheNames().contains("t"));
    }

    @Test
    void putNullValueShouldEvict() {
        SpringCacheManagerAdapter adapter = new SpringCacheManagerAdapter(
                new LocalCacheManager(LocalCacheConfig.ofDefault("null"), null));
        org.springframework.cache.Cache cache = adapter.getCache("t");
        cache.put("k", "v");
        cache.put("k", null);
        TestIo.output("afterPutNull", cache.get("k"));
        assertNull(cache.get("k"));
    }

    @Test
    void callableGetShouldLoadThroughCacheAndWrapCheckedException() {
        SpringCacheManagerAdapter adapter = new SpringCacheManagerAdapter(
                new LocalCacheManager(LocalCacheConfig.ofDefault("callable"), null));
        org.springframework.cache.Cache cache = adapter.getCache("t");

        assertEquals("loaded", cache.get("k", (Callable<String>) () -> "loaded"));
        // 第二次命中缓存（callable 不再执行）
        assertEquals("loaded", cache.get("k", (Callable<String>) () -> "other"));

        assertThrows(org.springframework.cache.Cache.ValueRetrievalException.class,
                () -> cache.get("bad", (Callable<String>) () -> {
                    throw new IllegalStateException("boom");
                }));
        TestIo.output("valueRetrievalExceptionWrapped", true);
    }

    @Test
    void evictIfPresentShouldReportPresence() {
        SpringCacheManagerAdapter adapter = new SpringCacheManagerAdapter(
                new LocalCacheManager(LocalCacheConfig.ofDefault("evict"), null));
        org.springframework.cache.Cache cache = adapter.getCache("t");
        cache.put("k", "v");
        assertTrue(cache.evictIfPresent("k"));
        assertTrue(cache.invalidate());
    }

}
