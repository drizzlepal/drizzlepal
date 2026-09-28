package com.drizzlepal.commons.cache.twolevel;

import com.drizzlepal.commons.cache.AbstractRedisCacheIntegrationTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.cache.local.LocalCache;
import com.drizzlepal.commons.cache.local.LocalCacheConfig;
import com.drizzlepal.commons.cache.message.CacheInvalidationPublisher;
import com.drizzlepal.commons.cache.redis.RedisCache;
import com.drizzlepal.commons.cache.redis.RedisCacheConfig;
import com.drizzlepal.commons.cache.redis.RedisCacheManager;
import com.drizzlepal.commons.test.TestIo;

/**
 * 二级缓存集成测试（真实 Redis 容器）：双实例模拟失效广播传播。
 */
class TwoLevelCacheIntegrationTest extends AbstractRedisCacheIntegrationTest {

    private TwoLevelCache newCache(String name, String selfId) {
        LocalCache level1 = new LocalCache(new LocalCacheConfig(name, 128, Duration.ofMinutes(5), null,
                com.drizzlepal.commons.cache.eviction.EvictionPolicy.LRU));
        RedisCache level2 = new RedisCache(new RedisCacheConfig(name, RedisCacheConfig.DEFAULT_KEY_PREFIX, null),
                cacheRedisTemplate);
        return new TwoLevelCache(name, level1, level2,
                new CacheInvalidationPublisher(cacheRedisTemplate, RedisCache.INVALIDATION_CHANNEL), selfId);
    }

    @Test
    void shouldFillL1FromL2AndPropagateInvalidationAcrossInstances() throws InterruptedException {
        RedisCacheManager l2Manager = new RedisCacheManager(cacheRedisTemplate,
                RedisCacheConfig.ofDefault("default"), null);
        TwoLevelCacheManager managerA = new TwoLevelCacheManager(l2Manager, cacheRedisTemplate, listenerContainer,
                LocalCacheConfig.ofDefault("a"), null, RedisCache.INVALIDATION_CHANNEL);
        TwoLevelCacheManager managerB = new TwoLevelCacheManager(l2Manager, cacheRedisTemplate, listenerContainer,
                LocalCacheConfig.ofDefault("b"), null, RedisCache.INVALIDATION_CHANNEL);

        TwoLevelCache cacheA = (TwoLevelCache) managerA.getCache("shared");
        TwoLevelCache cacheB = (TwoLevelCache) managerB.getCache("shared");

        // A 写入：L2 + A 的 L1，广播使 B 的 L1 失效（本就为空）
        cacheA.put("k", "v1");
        assertEquals("v1", cacheA.get("k", String.class).orElse(null));

        // B 读取：B 的 L1 miss → 命中 L2 → 回填 B 的 L1
        assertEquals("v1", cacheB.get("k", String.class).orElse(null));

        // A 更新：广播失效 B 的 L1；B 再次读取拿到 L2 新值
        cacheA.put("k", "v2");
        Thread.sleep(200);
        TestIo.output("bAfterInvalidation", cacheB.get("k", String.class));
        assertEquals("v2", cacheB.get("k", String.class).orElse(null));

        // A evict：L2 删除 + 广播；B 读取为空
        cacheA.evict("k");
        Thread.sleep(200);
        TestIo.output("bAfterEvict", cacheB.get("k", String.class));
        assertFalse(cacheB.get("k", String.class).isPresent());
        assertFalse(Optional.ofNullable(cacheB.level2().get("k", String.class).orElse(null)).isPresent());
    }

    @Test
    void shouldAutoRefreshOnMissThroughL2AndFillL1() {
        TwoLevelCacheManager manager = new TwoLevelCacheManager(new RedisCacheManager(cacheRedisTemplate,
                RedisCacheConfig.ofDefault("default"), null), cacheRedisTemplate, listenerContainer,
                LocalCacheConfig.ofDefault("w"), null, RedisCache.INVALIDATION_CHANNEL);
        TwoLevelCache cache = (TwoLevelCache) manager.getCache("loader");
        Optional<String> value = cache.get("k", String.class, () -> "loaded");
        TestIo.output("loaded", value);
        assertEquals("loaded", value.orElse(null));
        // 回填后 L1 与 L2 均可命中
        assertEquals("loaded", cache.level1().get("k", String.class).orElse(null));
        assertEquals("loaded", cache.level2().get("k", String.class).orElse(null));
    }

    @Test
    void refreshShouldRewriteBothLevels() {
        TwoLevelCacheManager manager = new TwoLevelCacheManager(new RedisCacheManager(cacheRedisTemplate,
                RedisCacheConfig.ofDefault("default"), null), cacheRedisTemplate, listenerContainer,
                LocalCacheConfig.ofDefault("r"), null, RedisCache.INVALIDATION_CHANNEL);
        TwoLevelCache cache = (TwoLevelCache) manager.getCache("manual");
        cache.put("k", "old");
        Optional<String> refreshed = cache.refresh("k", String.class, () -> "new");
        TestIo.output("refreshed", refreshed);
        assertEquals("new", refreshed.orElse(null));
        assertEquals("new", cache.level1().get("k", String.class).orElse(null));
        assertEquals("new", cache.level2().get("k", String.class).orElse(null));
    }

    @Test
    void microserviceProfileShouldAssembleTwoLevelCacheManager() {
        org.springframework.boot.test.context.runner.ApplicationContextRunner runner =
                new org.springframework.boot.test.context.runner.ApplicationContextRunner()
                        .withConfiguration(org.springframework.boot.autoconfigure.AutoConfigurations.of(
                                com.drizzlepal.commons.cache.spring.RedisSupportConfiguration.class,
                                com.drizzlepal.commons.cache.spring.CacheAutoConfiguration.class))
                        .withBean("connectionFactory",
                                org.springframework.data.redis.connection.RedisConnectionFactory.class,
                                () -> {
                                    var f = new org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory(
                                            REDIS.getHost(), REDIS.getMappedPort(6379));
                                    f.afterPropertiesSet();
                                    return f;
                                })
                        .withInitializer(
                                context -> context.getEnvironment().setActiveProfiles("microservice"));
        runner.run(context -> {
            TestIo.output("cacheManager",
                    context.getBean(com.drizzlepal.commons.cache.api.CacheManager.class).getClass().getSimpleName());
            assertTrue(context.getBean(com.drizzlepal.commons.cache.api.CacheManager.class)
                    instanceof TwoLevelCacheManager);
        });
    }

    @Test
    void explicitRedisTypeShouldAssembleRedisCacheManager() {
        org.springframework.boot.test.context.runner.ApplicationContextRunner runner =
                new org.springframework.boot.test.context.runner.ApplicationContextRunner()
                        .withConfiguration(org.springframework.boot.autoconfigure.AutoConfigurations.of(
                                com.drizzlepal.commons.cache.spring.RedisSupportConfiguration.class,
                                com.drizzlepal.commons.cache.spring.CacheAutoConfiguration.class))
                        .withBean("connectionFactory",
                                org.springframework.data.redis.connection.RedisConnectionFactory.class,
                                () -> {
                                    var f = new org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory(
                                            REDIS.getHost(), REDIS.getMappedPort(6379));
                                    f.afterPropertiesSet();
                                    return f;
                                })
                        .withPropertyValues("drizzlepal.cache.type=REDIS");
        runner.run(context -> {
            TestIo.output("cacheManager",
                    context.getBean(com.drizzlepal.commons.cache.api.CacheManager.class).getClass().getSimpleName());
            assertTrue(context.getBean(com.drizzlepal.commons.cache.api.CacheManager.class)
                    instanceof com.drizzlepal.commons.cache.redis.RedisCacheManager);
        });
    }

    @Test
    void onInvalidationShouldFilterSelfForeignCacheAndSupportClear() {
        TwoLevelCache cache = newCache("filter", "instance-A");
        cache.put("k", "v");
        assertTrue(cache.level1().get("k", String.class).isPresent());

        // 自身消息忽略（L1 保留）
        cache.onInvalidation(new com.drizzlepal.commons.cache.message.CacheInvalidationMessage(
                "filter", "k", false, "instance-A"));
        assertTrue(cache.level1().get("k", String.class).isPresent());

        // 外来实例失效：L1 被清
        cache.onInvalidation(new com.drizzlepal.commons.cache.message.CacheInvalidationMessage(
                "filter", "k", false, "instance-B"));
        assertFalse(cache.level1().get("k", String.class).isPresent());

        // cacheName 不匹配：不清本缓存
        cache.put("k", "v");
        cache.onInvalidation(new com.drizzlepal.commons.cache.message.CacheInvalidationMessage(
                "other-cache", "k", false, "instance-B"));
        assertTrue(cache.level1().get("k", String.class).isPresent());

        // clear 广播：清空 L1
        cache.onInvalidation(new com.drizzlepal.commons.cache.message.CacheInvalidationMessage(
                "filter", null, true, "instance-B"));
        TestIo.output("l1SizeAfterClearBroadcast", cache.level1().size());
        assertEquals(0, cache.level1().size());
    }

}
