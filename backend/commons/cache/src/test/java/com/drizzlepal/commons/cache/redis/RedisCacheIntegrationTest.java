package com.drizzlepal.commons.cache.redis;

import com.drizzlepal.commons.cache.AbstractRedisCacheIntegrationTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/** Redis 远程缓存集成测试（真实 Redis 容器）。 */
class RedisCacheIntegrationTest extends AbstractRedisCacheIntegrationTest {

    @Test
    void shouldPutGetEvictAndClearWithJsonEnvelope() {
        RedisCache cache = new RedisCache(new RedisCacheConfig("unit", RedisCacheConfig.DEFAULT_KEY_PREFIX, null),
                cacheRedisTemplate);
        cache.put("k", "v");
        TestIo.output("getBeforeEvict", cache.get("k", String.class));
        assertEquals("v", cache.get("k", String.class).orElseGet(() -> null));
        cache.evict("k");
        TestIo.output("getAfterEvict", cache.get("k", String.class));
        assertFalse(cache.get("k", String.class).isPresent());
        cache.put("a", 1);
        cache.put("b", 2);
        cache.clear();
        assertEquals(0, cache.get("a", Integer.class).isPresent() ? 1 : 0);
        assertFalse(cache.get("b", Integer.class).isPresent());
    }

    @Test
    void shouldExpireAfterTtl() throws InterruptedException {
        RedisCache cache = new RedisCache(new RedisCacheConfig("ttl", RedisCacheConfig.DEFAULT_KEY_PREFIX, null),
                cacheRedisTemplate);
        cache.put("k", "v", Duration.ofMillis(200));
        assertTrue(cache.get("k", String.class).isPresent());
        Thread.sleep(400);
        TestIo.output("getAfterTtl", cache.get("k", String.class));
        assertFalse(cache.get("k", String.class).isPresent());
    }

    @Test
    void shouldAutoRefreshOnMissAndLoadComplexValue() {
        RedisCache cache = new RedisCache(RedisCacheConfig.ofDefault("refresh"), cacheRedisTemplate);
        AtomicInteger loaderCalls = new AtomicInteger();
        record Point(int x, int y) { }
        Optional<Point> first = cache.get("point", Point.class, () -> {
            loaderCalls.incrementAndGet();
            return new Point(3, 4);
        });
        Optional<Point> second = cache.get("point", Point.class, () -> {
            loaderCalls.incrementAndGet();
            return new Point(9, 9);
        });
        TestIo.input("loaderCalls", loaderCalls.get());
        TestIo.output("first", first);
        TestIo.output("second", second);
        assertTrue(first.isPresent());
        assertEquals(3, second.orElseThrow().x());
        assertEquals(1, loaderCalls.get());
    }

    @Test
    void refreshShouldOverwriteExistingValue() {
        RedisCache cache = new RedisCache(RedisCacheConfig.ofDefault("manual"), cacheRedisTemplate);
        cache.put("k", "old");
        Optional<String> refreshed = cache.refresh("k", String.class, () -> "new");
        TestIo.output("refreshed", refreshed);
        assertEquals("new", refreshed.orElseGet(() -> null));
        assertEquals("new", cache.get("k", String.class).orElseGet(() -> null));
    }

    @Test
    void getWithoutLoaderShouldNotRefresh() {
        RedisCache cache = new RedisCache(RedisCacheConfig.ofDefault("plain"), cacheRedisTemplate);
        TestIo.output("plainGet", cache.get("missing", String.class));
        assertFalse(cache.get("missing", String.class).isPresent());
        assertEquals(0, cache.stats().getLoadSuccessCount());
    }

    @Test
    void shouldSelfHealWhenCachedTypeMismatched() {
        RedisCache cache = new RedisCache(RedisCacheConfig.ofDefault("mismatch"), cacheRedisTemplate);
        cache.put("k", "string-value");
        // 期望类型与缓存值不匹配：抛出类型错误前按脏数据处理 → 失效 + 未命中
        Optional<Integer> mismatched = cache.get("k", Integer.class);
        TestIo.output("mismatchedGet", mismatched);
        assertFalse(mismatched.isPresent());
        // 脏数据已被自动清理，可重新写入与读取
        cache.put("k", "recovered");
        assertEquals("recovered", cache.get("k", String.class).orElseGet(() -> null));
    }

    @Test
    void shouldTreatNullLoaderResultAsRemoval() {
        RedisCache cache = new RedisCache(RedisCacheConfig.ofDefault("null"), cacheRedisTemplate);
        cache.put("k", "v");
        Optional<String> result = cache.refresh("k", String.class, () -> null);
        TestIo.output("nullRefreshResult", result);
        assertFalse(result.isPresent());
        assertFalse(cache.get("k", String.class).isPresent());
    }

}
