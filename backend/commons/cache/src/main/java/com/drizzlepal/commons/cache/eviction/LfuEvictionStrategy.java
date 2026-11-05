package com.drizzlepal.commons.cache.eviction;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;

/**
 * LFU 淘汰策略：频次桶（频次 → 桶内 FIFO 链）+ 最小频次指针，写入与访问均 O(1) 均摊。
 * <p>
 * 内部方法以对象锁串行，避免分段结构的竞态。
 * </p>
 */
public class LfuEvictionStrategy implements EvictionStrategy {

    private final Map<String, Long> frequency = new HashMap<>();

    private final Map<Long, LinkedHashSet<String>> buckets = new HashMap<>();

    private long minFrequency;

    /** 构造 LFU 策略。 */
    public LfuEvictionStrategy() {
        this.minFrequency = 0L;
    }

    @Override
    public synchronized void onPut(String key, long expireAtMillis) {
        if (frequency.containsKey(key)) {
            onAccess(key);
            return;
        }
        frequency.put(key, 1L);
        buckets.computeIfAbsent(1L, unused -> new LinkedHashSet<>()).add(key);
        minFrequency = 1L;
    }

    @Override
    public synchronized void onAccess(String key) {
        Long current = frequency.get(key);
        if (current == null) {
            return;
        }
        long next = current + 1;
        frequency.put(key, next);
        LinkedHashSet<String> bucket = buckets.get(current);
        bucket.remove(key);
        if (bucket.isEmpty()) {
            buckets.remove(current);
            if (minFrequency == current) {
                minFrequency = next;
            }
        }
        buckets.computeIfAbsent(next, unused -> new LinkedHashSet<>()).add(key);
    }

    @Override
    public synchronized void onRemove(String key) {
        Long current = frequency.remove(key);
        if (current == null) {
            return;
        }
        LinkedHashSet<String> bucket = buckets.get(current);
        if (bucket != null) {
            bucket.remove(key);
            if (bucket.isEmpty()) {
                buckets.remove(current);
                if (minFrequency == current) {
                    minFrequency = buckets.isEmpty() ? 0L
                            : buckets.keySet().stream().min(Long::compare).orElseGet(() -> 0L);
                }
            }
        }
    }

    @Override
    public synchronized String evictCandidate() {
        LinkedHashSet<String> bucket = buckets.get(minFrequency);
        if (bucket == null || bucket.isEmpty()) {
            return null;
        }
        return bucket.iterator().next();
    }

    @Override
    public synchronized int size() {
        return frequency.size();
    }

}
