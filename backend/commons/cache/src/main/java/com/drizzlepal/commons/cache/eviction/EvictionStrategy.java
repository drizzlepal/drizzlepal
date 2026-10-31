package com.drizzlepal.commons.cache.eviction;

/**
 * 淘汰策略接口：只维护 key 索引结构，不感知缓存值；条目的实际删除由 {@code LocalCache} 执行并回调
 * {@link #onRemove(String)}。
 * <p>
 * 实现类须自行保证线程安全。
 * </p>
 */
public interface EvictionStrategy {

    /**
     * 新条目写入索引。
     *
     * @param key
     *        缓存键
     * @param expireAtMillis
     *        条目过期时刻（epoch 毫秒），0 表示无过期
     */
    void onPut(String key, long expireAtMillis);

    /**
     * 缓存键被访问（LRU/LFU 需要更新热度）。
     *
     * @param key
     *        缓存键
     */
    void onAccess(String key);

    /**
     * 缓存键被移除（含过期清理与主动失效）。
     *
     * @param key
     *        缓存键
     */
    void onRemove(String key);

    /**
     * 选出容量满时的淘汰候选（不执行删除）。
     *
     * @return 候选键，索引为空返回 null
     */
    String evictCandidate();

    /**
     * 当前索引条目数（近似值）。
     *
     * @return 条目数
     */
    int size();

}
