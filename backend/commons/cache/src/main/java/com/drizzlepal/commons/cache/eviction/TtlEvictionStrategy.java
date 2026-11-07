package com.drizzlepal.commons.cache.eviction;

import java.util.Comparator;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.concurrent.ConcurrentHashMap;

/**
 * TTL 淘汰策略：容量满时淘汰最早到期条目（最小堆 + 惰性去重）。
 */
public class TtlEvictionStrategy implements EvictionStrategy {

    /**
     * 键到过期时刻的索引映射，用于快速校验堆项是否已过期或被更新。
     */
    private final Map<String, Long> expireIndex = new ConcurrentHashMap<>();

    /**
     * 按过期时刻排序的最小堆，堆顶为最早到期的条目，TTL 淘汰时优先淘汰。
     */
    private final PriorityQueue<Map.Entry<String, Long>> heap = new PriorityQueue<>(
            Comparator.comparingLong(Map.Entry::getValue));

    /** 构造 TTL 策略。 */
    public TtlEvictionStrategy() {}

    @Override
    public void onPut(String key, long expireAtMillis) {
        expireIndex.put(key, expireAtMillis);
        // 惰性入堆：重复 key 时旧堆项靠 evictCandidate 校验 expireIndex 清理
        synchronized (heap) {
            heap.offer(Map.entry(key, expireAtMillis));
        }
    }

    @Override
    public void onAccess(String key) {
        // TTL 策略与访问热度无关
    }

    @Override
    public void onRemove(String key) {
        expireIndex.remove(key);
    }

    @Override
    public String evictCandidate() {
        synchronized (heap) {
            while (!heap.isEmpty()) {
                Map.Entry<String, Long> candidate = heap.peek();
                Long current = expireIndex.get(candidate.getKey());
                if (current == null) {
                    heap.poll();
                    continue;
                }
                if (!current.equals(candidate.getValue())) {
                    // 堆内为旧过期时刻，弹出后由 onPut 时的新堆项接管
                    heap.poll();
                    continue;
                }
                return candidate.getKey();
            }
            return expireIndex.isEmpty() ? null : expireIndex.keySet().iterator().next();
        }
    }

    @Override
    public int size() {
        return expireIndex.size();
    }

}
