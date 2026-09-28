package com.drizzlepal.commons.cache.api;

/**
 * 缓存统计快照（不可变）：命中/未命中/淘汰/加载计数与命中率。
 */
public record CacheStats(long hitCount, long missCount, long evictionCount, long loadSuccessCount,
        long loadFailureCount) {

    /**
     * 构造统计快照。
     *
     * @param hitCount
     *        命中次数
     * @param missCount
     *        未命中次数
     * @param evictionCount
     *        淘汰次数
     * @param loadSuccessCount
     *        回源加载成功次数
     * @param loadFailureCount
     *        回源加载失败次数
     */
    public CacheStats {
    }

    /**
     * 命中率（无请求时返回 0）。
     *
     * @return 命中率，区间 [0,1]
     */
    public double hitRate() {
        long total = hitCount + missCount;
        return total == 0 ? 0d : (double) hitCount / total;
    }

}
