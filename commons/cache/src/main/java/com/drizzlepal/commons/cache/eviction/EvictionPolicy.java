package com.drizzlepal.commons.cache.eviction;

/**
 * 缓存淘汰策略枚举。
 */
public enum EvictionPolicy {

    /** 最近最少使用。 */
    LRU,

    /** 最不经常使用（频次 + 老化）。 */
    LFU,

    /** 先进先出（按写入顺序）。 */
    FIFO,

    /** 最先过期优先（容量满时淘汰最早到期条目）。 */
    TTL

}
