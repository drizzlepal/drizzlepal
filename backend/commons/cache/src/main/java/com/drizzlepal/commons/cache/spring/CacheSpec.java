package com.drizzlepal.commons.cache.spring;

import java.time.Duration;

import com.drizzlepal.commons.cache.eviction.EvictionPolicy;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 缓存规格：容量与过期策略。
 */
@Data
@AllArgsConstructor
public class CacheSpec {

    /** 容量上限（条目数）。 */
    private Integer capacity;

    /** 写入后过期时长。 */
    private Duration expireAfterWrite;

    /** 访问后过期时长。 */
    private Duration expireAfterAccess;

    /** 淘汰策略名（LRU/LFU/FIFO/TTL）。 */
    private EvictionPolicy evictionPolicy;

}
