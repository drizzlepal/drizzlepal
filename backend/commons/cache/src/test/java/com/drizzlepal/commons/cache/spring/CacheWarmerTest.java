package com.drizzlepal.commons.cache.spring;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.cache.api.Cache;
import com.drizzlepal.commons.cache.api.CacheManager;
import com.drizzlepal.commons.cache.api.CacheWarmer;
import com.drizzlepal.commons.cache.local.LocalCacheConfig;
import com.drizzlepal.commons.cache.local.LocalCacheManager;
import com.drizzlepal.commons.test.TestIo;

/** 缓存预热 SPI 测试：自动装配后按序调用预热实现。 */
class CacheWarmerTest {

    @Test
    void shouldWarmCachesInOrderAfterManagerCreation() {
        LocalCacheManager cacheManager = new LocalCacheManager(LocalCacheConfig.ofDefault("warm"), null);
        List<String> warmedOrder = new java.util.ArrayList<>();

        CacheWarmer second = new CacheWarmer() {
            @Override
            public String cacheName() {
                return "warm-cache";
            }

            @Override
            public void warm(Cache cache) {
                warmedOrder.add("second");
                cache.put("greeting", "hello");
            }

            @Override
            public int order() {
                return 2;
            }
        };

        CacheWarmer first = new CacheWarmer() {
            @Override
            public String cacheName() {
                return "warm-cache";
            }

            @Override
            public void warm(Cache cache) {
                warmedOrder.add("first");
                cache.put("greeting", "first-wins");
            }
        };

        TestIo.input("warmers", List.of("first(order=0)", "second(order=2)"));
        new CacheAutoConfiguration().warmCaches(cacheManager, List.of(second, first));
        TestIo.output("warmedOrder", warmedOrder);
        TestIo.output("cacheValue", cacheManager.getCache("warm-cache").get("greeting", String.class));

        assertEquals(List.of("first", "second"), warmedOrder);
        // 预热按顺序执行，后执行者覆盖写入
        assertEquals("hello", cacheManager.getCache("warm-cache").get("greeting", String.class).orElse(null));
    }

}
