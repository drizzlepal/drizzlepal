package com.drizzlepal.commons.cache.eviction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/** 淘汰策略算法行为测试。 */
class EvictionStrategyTest {

    @Test
    void lruShouldEvictLeastRecentlyAccessedKey() {
        EvictionStrategy strategy = EvictionStrategyFactory.create(EvictionPolicy.LRU);
        strategy.onPut("k1", 0);
        strategy.onPut("k2", 0);
        strategy.onPut("k3", 0);
        strategy.onAccess("k1");
        String candidate = strategy.evictCandidate();
        TestIo.input("accessOrder", "k3 -> k2 -> k1");
        TestIo.output("evictCandidate", candidate);
        assertEquals("k2", candidate);
    }

    @Test
    void lfuShouldEvictLowestFrequencyKey() {
        EvictionStrategy strategy = EvictionStrategyFactory.create(EvictionPolicy.LFU);
        strategy.onPut("k1", 0);
        strategy.onPut("k2", 0);
        strategy.onPut("k3", 0);
        strategy.onAccess("k1");
        strategy.onAccess("k1");
        strategy.onAccess("k2");
        String candidate = strategy.evictCandidate();
        TestIo.input("frequencies", "k1=3,k2=2,k3=1");
        TestIo.output("evictCandidate", candidate);
        assertEquals("k3", candidate);
    }

    @Test
    void fifoShouldEvictEarliestInsertedKey() {
        EvictionStrategy strategy = EvictionStrategyFactory.create(EvictionPolicy.FIFO);
        strategy.onPut("k1", 0);
        strategy.onPut("k2", 0);
        strategy.onAccess("k1");
        String candidate = strategy.evictCandidate();
        TestIo.input("insertionOrder", "k1,k2");
        TestIo.output("evictCandidate", candidate);
        assertEquals("k1", candidate);
    }

    @Test
    void ttlShouldEvictEarliestExpiringKey() {
        EvictionStrategy strategy = EvictionStrategyFactory.create(EvictionPolicy.TTL);
        strategy.onPut("k1", 3000L);
        strategy.onPut("k2", 1000L);
        strategy.onPut("k3", 2000L);
        String candidate = strategy.evictCandidate();
        TestIo.input("expireAtMillis", "k1=3000,k2=1000,k3=2000");
        TestIo.output("evictCandidate", candidate);
        assertEquals("k2", candidate);
    }

    @Test
    void strategiesShouldReturnNullWhenEmpty() {
        for (EvictionPolicy policy : EvictionPolicy.values()) {
            EvictionStrategy strategy = EvictionStrategyFactory.create(policy);
            strategy.onPut("k1", 0);
            strategy.onRemove("k1");
            TestIo.output(policy.name() + "_evictCandidateWhenEmpty", strategy.evictCandidate());
            assertNull(strategy.evictCandidate(), policy.name());
            assertEquals(0, strategy.size());
        }
    }

}
