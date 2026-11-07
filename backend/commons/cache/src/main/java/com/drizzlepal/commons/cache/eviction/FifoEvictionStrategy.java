package com.drizzlepal.commons.cache.eviction;

import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * FIFO 淘汰策略：按写入顺序链式集合，写 O(1)、淘汰取队首。
 */
public class FifoEvictionStrategy implements EvictionStrategy {

    /**
     * 记录键写入先后顺序的集合，FIFO 淘汰时取队首作为候选。
     */
    private final Set<String> insertionOrder = new LinkedHashSet<>();

    /** 构造 FIFO 策略。 */
    public FifoEvictionStrategy() {}

    @Override
    public synchronized void onPut(String key, long expireAtMillis) {
        // 重复写入视为重新入队（FIFO 以最新写入时刻为准）
        insertionOrder.remove(key);
        insertionOrder.add(key);
    }

    @Override
    public synchronized void onAccess(String key) {
        // FIFO 与访问热度无关
    }

    @Override
    public synchronized void onRemove(String key) {
        insertionOrder.remove(key);
    }

    @Override
    public synchronized String evictCandidate() {
        Iterator<String> iterator = insertionOrder.iterator();
        return iterator.hasNext() ? iterator.next() : null;
    }

    @Override
    public synchronized int size() {
        return insertionOrder.size();
    }

}
