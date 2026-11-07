package com.drizzlepal.commons.cache.eviction;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * LRU 淘汰策略：访问序双向链表（{@link LinkedHashMap} accessOrder），O(1) 更新与淘汰。
 */
public class LruEvictionStrategy implements EvictionStrategy {

    /**
     * 记录键访问先后顺序的映射，键为缓存键，值为上次访问时刻，LRU 淘汰时取最早访问者。
     */
    private final Map<String, Long> accessOrder;

    /** 构造 LRU 策略。 */
    public LruEvictionStrategy() {
        this.accessOrder = Collections.synchronizedMap(new LinkedHashMap<>(16, 0.75f, true));
    }

    @Override
    public void onPut(String key, long expireAtMillis) {
        accessOrder.put(key, expireAtMillis);
    }

    @Override
    public void onAccess(String key) {
        if (accessOrder.containsKey(key)) {
            // LinkedHashMap accessOrder：get/containsKey 即刷新访问位
            accessOrder.get(key);
        }
    }

    @Override
    public void onRemove(String key) {
        accessOrder.remove(key);
    }

    @Override
    public String evictCandidate() {
        synchronized (accessOrder) {
            return accessOrder.keySet().stream().findFirst().orElseGet(() -> null);
        }
    }

    @Override
    public int size() {
        return accessOrder.size();
    }

}
