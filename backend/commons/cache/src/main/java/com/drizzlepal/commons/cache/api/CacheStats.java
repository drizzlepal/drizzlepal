package com.drizzlepal.commons.cache.api;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 缓存统计快照（不可变）：命中/未命中/淘汰/加载计数与命中率。
 */
@Data
@AllArgsConstructor
public class CacheStats {

    /** 命中次数。 */
    private long hitCount;

    /** 未命中次数。 */
    private long missCount;

    /** 淘汰次数。 */
    private long evictionCount;

    /** 回源加载成功次数。 */
    private long loadSuccessCount;

    /** 回源加载失败次数。 */
    private long loadFailureCount;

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
