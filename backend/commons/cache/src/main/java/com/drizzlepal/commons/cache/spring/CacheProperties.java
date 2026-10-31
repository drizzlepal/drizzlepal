package com.drizzlepal.commons.cache.spring;

import java.time.Duration;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;

import com.drizzlepal.commons.cache.eviction.EvictionPolicy;

/**
 * 缓存配置属性（{@code drizzlepal.cache.*}）。
 *
 * @param type
 *        缓存策略类型（默认 LOCAL）
 * @param defaultSpec
 *        默认缓存规格
 * @param specs
 *        按缓存区域名覆盖的规格
 * @param l1ExpireAfterWrite
 *        二级缓存 L1 默认短 TTL（一致性兜底，默认 5 分钟）
 * @param invalidationChannel
 *        失效广播频道（默认 {@code drizzlepal:cache:invalidate}）
 */
@ConfigurationProperties(prefix = "drizzlepal.cache")
public record CacheProperties(CacheType type, Spec defaultSpec, Map<String, Spec> specs, Duration l1ExpireAfterWrite,
        String invalidationChannel) {

    /**
     * 缓存策略类型。
     */
    public enum CacheType {

        /** 仅本地缓存。 */
        LOCAL,

        /** 仅远程 Redis 缓存。 */
        REDIS,

        /** 二级缓存（L1=本地，L2=Redis）。 */
        TWO_LEVEL

    }

    /**
     * 缓存规格。
     *
     * @param capacity
     *        容量上限（条目数）
     * @param expireAfterWrite
     *        写入后过期时长
     * @param expireAfterAccess
     *        访问后过期时长
     * @param evictionPolicy
     *        淘汰策略名（LRU/LFU/FIFO/TTL）
     */
    public record Spec(Integer capacity, Duration expireAfterWrite, Duration expireAfterAccess,
            EvictionPolicy evictionPolicy) {}

    /**
     * 补全缺省值的属性副本。
     *
     * @return 规整后的属性
     */
    public CacheProperties normalized() {
        return new CacheProperties(type == null ? CacheType.LOCAL : type,
                defaultSpec == null ? new Spec(null, null, null, null) : defaultSpec, specs == null ? Map.of() : specs,
                l1ExpireAfterWrite == null ? Duration.ofMinutes(5) : l1ExpireAfterWrite,
                invalidationChannel == null || invalidationChannel.isBlank()
                        ? "drizzlepal:cache:invalidate"
                        : invalidationChannel);
    }

}
