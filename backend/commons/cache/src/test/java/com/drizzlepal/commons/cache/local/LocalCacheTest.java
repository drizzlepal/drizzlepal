package com.drizzlepal.commons.cache.local;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.cache.api.CacheStats;
import com.drizzlepal.commons.cache.eviction.EvictionPolicy;
import com.drizzlepal.commons.test.TestIo;

/** 本地缓存行为测试：读写/过期/容量淘汰/自动刷新/统计。 */
class LocalCacheTest {

    @Test
    void shouldGetPutEvictAndClear() {
        LocalCache cache = new LocalCache(LocalCacheConfig.ofDefault("unit"));
        cache.put("k", "v");
        TestIo.output("getBeforeEvict", cache.get("k", String.class));
        assertTrue(cache.get("k", String.class).isPresent());
        cache.evict("k");
        TestIo.output("getAfterEvict", cache.get("k", String.class));
        assertFalse(cache.get("k", String.class).isPresent());
        cache.put("a", 1);
        cache.put("b", 2);
        cache.clear();
        TestIo.output("sizeAfterClear", cache.size());
        assertEquals(0, cache.size());
    }

    @Test
    void shouldExpireAfterWrite() throws InterruptedException {
        LocalCache cache = new LocalCache(
                new LocalCacheConfig("ttl", 16, Duration.ofMillis(50), null, EvictionPolicy.LRU));
        cache.put("k", "v");
        assertTrue(cache.get("k", String.class).isPresent());
        Thread.sleep(80);
        TestIo.output("getAfterTtl", cache.get("k", String.class));
        assertFalse(cache.get("k", String.class).isPresent());
    }

    @Test
    void shouldEvictByCapacityWithLruPolicy() {
        LocalCache cache = new LocalCache(new LocalCacheConfig("cap", 3, null, null, EvictionPolicy.LRU));
        cache.put("k1", 1);
        cache.put("k2", 2);
        cache.put("k3", 3);
        cache.get("k1", Integer.class);
        cache.put("k4", 4);
        TestIo.output("keys", List.of("k1", "k2", "k3", "k4").stream()
                .map(key -> key + "=" + cache.get(key, Integer.class).orElseGet(() -> null)).toList());
        assertTrue(cache.get("k1", Integer.class).isPresent());
        assertFalse(cache.get("k2", Integer.class).isPresent());
        CacheStats stats = cache.stats();
        TestIo.output("evictionCount", stats.getEvictionCount());
        assertTrue(stats.getEvictionCount() >= 1);
    }

    @Test
    void shouldAutoRefreshOnMissWithLoader() {
        LocalCache cache = new LocalCache(LocalCacheConfig.ofDefault("refresh"));
        AtomicInteger loaderCalls = new AtomicInteger();
        Optional<String> first = cache.get("k", String.class, () -> {
            loaderCalls.incrementAndGet();
            return "loaded";
        });
        Optional<String> second = cache.get("k", String.class, () -> {
            loaderCalls.incrementAndGet();
            return "loaded-again";
        });
        TestIo.input("loaderCalls", loaderCalls.get());
        TestIo.output("first", first);
        TestIo.output("second", second);
        assertTrue(first.isPresent());
        assertEquals("loaded", second.orElseGet(() -> null));
        assertEquals(1, loaderCalls.get());
        assertEquals(1, cache.stats().getLoadSuccessCount());
    }

    @Test
    void shouldNotCacheNullLoaderResult() {
        LocalCache cache = new LocalCache(LocalCacheConfig.ofDefault("null"));
        Optional<String> result = cache.get("k", String.class, () -> null);
        TestIo.output("result", result);
        assertFalse(result.isPresent());
        assertEquals(0, cache.size());
    }

    @Test
    void refreshShouldAlwaysReloadAndOverwrite() {
        LocalCache cache = new LocalCache(LocalCacheConfig.ofDefault("manual"));
        cache.put("k", "old");
        Optional<String> refreshed = cache.refresh("k", String.class, () -> "new");
        TestIo.output("refreshed", refreshed);
        assertEquals("new", refreshed.orElseGet(() -> null));
        assertEquals("new", cache.get("k", String.class).orElseGet(() -> null));
    }

    @Test
    void getWithoutLoaderShouldNotRefresh() {
        LocalCache cache = new LocalCache(LocalCacheConfig.ofDefault("plain"));
        TestIo.output("plainGet", cache.get("missing", String.class));
        assertFalse(cache.get("missing", String.class).isPresent());
        assertEquals(0, cache.stats().getLoadSuccessCount());
    }

    @Test
    void shouldRejectMismatchedValueType() {
        LocalCache cache = new LocalCache(LocalCacheConfig.ofDefault("type"));
        cache.put("k", "string-value");
        TestIo.output("mismatch", assertThrows(IllegalArgumentException.class, () -> cache.get("k", Integer.class)));
        assertThrows(IllegalArgumentException.class, () -> cache.get("k", Integer.class));
    }

}
