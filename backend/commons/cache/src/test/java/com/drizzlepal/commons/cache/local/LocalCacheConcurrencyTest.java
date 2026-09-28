package com.drizzlepal.commons.cache.local;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.cache.eviction.EvictionPolicy;
import com.drizzlepal.commons.test.TestIo;

/** 并发行为测试：同 key 回源串行化（防击穿）与并发读写安全。 */
class LocalCacheConcurrencyTest {

    @Test
    void concurrentGetWithLoaderShouldLoadOncePerKey() throws InterruptedException {
        LocalCache cache = new LocalCache(LocalCacheConfig.ofDefault("concurrent"));
        AtomicInteger loaderCalls = new AtomicInteger();
        Set<String> loadedValues = ConcurrentHashMap.newKeySet();
        int threads = 16;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<java.util.concurrent.Future<?>> futures = new java.util.ArrayList<>();
        for (int i = 0; i < threads; i++) {
            futures.add(pool.submit(() -> {
                try {
                    start.await();
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
                cache.get("hot", String.class, () -> {
                    loaderCalls.incrementAndGet();
                    String value = "loaded-" + loaderCalls.get();
                    loadedValues.add(value);
                    return value;
                });
            }));
        }
        start.countDown();
        pool.shutdown();
        assertTrue(pool.awaitTermination(30, TimeUnit.SECONDS));
        futures.forEach(future -> assertTrue(future.isDone()));
        TestIo.input("threads", threads);
        TestIo.output("loaderCalls", loaderCalls.get());
        TestIo.output("distinctValues", loadedValues.size());
        assertEquals(1, loaderCalls.get());
        assertEquals(1, loadedValues.size());
        assertEquals(1, cache.stats().loadSuccessCount());
    }


    @Test
    void concurrentPutAndGetAcrossManyKeysShouldStayConsistent() throws InterruptedException {
        LocalCache cache = new LocalCache(
                new LocalCacheConfig("stress", 256, null, null, EvictionPolicy.LRU));
        ExecutorService pool = Executors.newFixedThreadPool(8);
        CountDownLatch start = new CountDownLatch(1);
        for (int t = 0; t < 8; t++) {
            final int threadIndex = t;
            pool.submit(() -> {
                try {
                    start.await();
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
                for (int i = 0; i < 200; i++) {
                    String key = "k" + ((threadIndex * 50 + i) % 300);
                    cache.put(key, i);
                    cache.get(key, Integer.class);
                }
            });
        }
        start.countDown();
        pool.shutdown();
        assertTrue(pool.awaitTermination(60, TimeUnit.SECONDS));
        TestIo.output("sizeAfterConcurrentWrite", cache.size());
        assertTrue(cache.size() <= 256 + 300);
        assertEquals(0, cache.stats().loadFailureCount());
    }

}
