package com.drizzlepal.commons.cache.spring;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.data.redis.connection.RedisConnectionFactory;

import com.drizzlepal.commons.cache.api.CacheManager;
import com.drizzlepal.commons.cache.local.LocalCache;
import com.drizzlepal.commons.cache.local.LocalCacheManager;
import com.drizzlepal.commons.test.TestIo;

/**
 * 缓存装配形态与按名规格测试（纯 runner，无容器）：
 * 单体自动 LOCAL、显式 type 优先、Redis 缺失兜底、specs 按缓存名绑定（容量/过期/淘汰策略）。
 * microservice/REDIS 形态需要真实 Redis 连接，见集成测试。
 */
class CacheAutoConfigurationProfilesTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(RedisSupportConfiguration.class, CacheAutoConfiguration.class))
            .withBean("connectionFactory", RedisConnectionFactory.class, () -> mock(RedisConnectionFactory.class));

    @Test
    void defaultWithoutProfileShouldUseLocalCacheManager() {
        runner.run(context -> {
            assertThat(context.getBean(CacheManager.class)).isInstanceOf(LocalCacheManager.class);
            assertThat(context).hasBean("springCacheManagerAdapter");
            assertThat(context).hasBean("cacheWarmersInitializer");
            TestIo.output("cacheManager", context.getBean(CacheManager.class).getClass().getSimpleName());
        });
    }

    @Test
    void microserviceProfileWithoutRedisFactoryShouldFallBackToLocal() {
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(RedisSupportConfiguration.class,
                        CacheAutoConfiguration.class))
                .withInitializer(context -> context.getEnvironment().setActiveProfiles("microservice"))
                .run(context -> {
                    TestIo.output("cacheManager",
                            context.getBean(CacheManager.class).getClass().getSimpleName());
                    assertThat(context.getBean(CacheManager.class)).isInstanceOf(LocalCacheManager.class);
                });
    }

    @Test
    void explicitLocalShouldOverrideMicroserviceProfile() {
        runner.withPropertyValues("drizzlepal.cache.type=LOCAL")
                .withInitializer(context -> context.getEnvironment().setActiveProfiles("microservice"))
                .run(context -> {
                    TestIo.output("cacheManager",
                            context.getBean(CacheManager.class).getClass().getSimpleName());
                    assertThat(context.getBean(CacheManager.class)).isInstanceOf(LocalCacheManager.class);
                });
    }

    @Test
    void perCacheNameSpecsShouldBindCapacityAndEvictionPolicy() {
        runner.withPropertyValues(
                "drizzlepal.cache.default-spec.expireAfterWrite=60s",
                "drizzlepal.cache.specs.small.capacity=2",
                "drizzlepal.cache.specs.small.evictionPolicy=LFU")
                .run(context -> {
                    CacheProperties properties = context.getBean(CacheProperties.class);
                    assertThat(properties.normalized().specs()).containsKey("small");
                    assertEquals(2, properties.normalized().specs().get("small").capacity());

                    LocalCacheManager manager = context.getBean(LocalCacheManager.class);
                    LocalCache small = (LocalCache) manager.getCache("small");
                    // LFU：k1 访问 2 次（频次 3），k2 频次 1，容量 2 → 放 k3 时淘汰 k2（LRU 会淘汰 k1）
                    small.put("k1", 1);
                    small.put("k2", 2);
                    small.get("k1", Integer.class);
                    small.get("k1", Integer.class);
                    small.put("k3", 3);
                    TestIo.output("smallEvictedKey", small.get("k2", Integer.class).isPresent() ? "k1" : "k2");
                    assertFalse(small.get("k2", Integer.class).isPresent());
                    assertTrue(small.get("k1", Integer.class).isPresent());
                    assertTrue(small.size() <= 2);
                });
    }

    @Test
    void perCacheNameSpecsShouldBindExpireAfterWrite() {
        runner.withPropertyValues(
                "drizzlepal.cache.default-spec.expireAfterWrite=60m",
                "drizzlepal.cache.specs.quick.expireAfterWrite=50ms")
                .run(context -> {
                    LocalCacheManager manager = context.getBean(LocalCacheManager.class);
                    LocalCache quick = (LocalCache) manager.getCache("quick");
                    quick.put("k", "v");
                    assertTrue(quick.get("k", String.class).isPresent());
                    try {
                        Thread.sleep(120);
                    } catch (InterruptedException ignored) {
                        Thread.currentThread().interrupt();
                    }
                    TestIo.output("quickAfterTtl", quick.get("k", String.class));
                    assertThat(quick.get("k", String.class)).isEmpty();
                });
    }

}
