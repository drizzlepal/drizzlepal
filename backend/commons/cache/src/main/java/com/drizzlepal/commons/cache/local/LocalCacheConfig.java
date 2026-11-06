package com.drizzlepal.commons.cache.local;

import java.time.Duration;

import com.drizzlepal.commons.cache.eviction.EvictionPolicy;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 本地缓存规格：容量、过期时间与淘汰策略。
 */
@Data
@NoArgsConstructor
public class LocalCacheConfig {

    /** 默认容量。 */
    public static final int DEFAULT_CAPACITY = 1024;

    /** 默认淘汰策略。 */
    public static final EvictionPolicy DEFAULT_POLICY = EvictionPolicy.LRU;

    /** 缓存区域名。 */
    private String name;

    /** 容量上限（条目数）。 */
    private int capacity;

    /** 写入后过期时长（null 表示不按写入时间过期）。 */
    private Duration expireAfterWrite;

    /** 访问后过期时长（null 表示不按访问时间过期；与写入过期取较晚者）。 */
    private Duration expireAfterAccess;

    /** 容量满时的淘汰策略。 */
    private EvictionPolicy policy;

    /**
     * 构造本地缓存规格，并补全缺省值。
     *
     * @param name
     *        缓存区域名
     * @param capacity
     *        容量上限（条目数），小于等于 0 时取默认值
     * @param expireAfterWrite
     *        写入后过期时长
     * @param expireAfterAccess
     *        访问后过期时长
     * @param policy
     *        容量满时的淘汰策略
     */
    public LocalCacheConfig(String name, int capacity, Duration expireAfterWrite,
            Duration expireAfterAccess, EvictionPolicy policy) {
        this.name = name;
        if (capacity <= 0) {
            capacity = DEFAULT_CAPACITY;
        }
        this.capacity = capacity;
        this.expireAfterWrite = expireAfterWrite;
        this.expireAfterAccess = expireAfterAccess;
        if (policy == null) {
            policy = DEFAULT_POLICY;
        }
        this.policy = policy;
    }

    /**
     * 默认规格。
     *
     * @param name
     *        缓存区域名
     * @return 默认配置实例
     */
    public static LocalCacheConfig ofDefault(String name) {
        return new LocalCacheConfig(name, DEFAULT_CAPACITY, null, null, DEFAULT_POLICY);
    }

}
