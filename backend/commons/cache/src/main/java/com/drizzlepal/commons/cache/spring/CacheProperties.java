package com.drizzlepal.commons.cache.spring;

import java.time.Duration;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;

import com.drizzlepal.commons.cache.eviction.EvictionPolicy;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 缓存配置属性（{@code drizzlepal.cache.*}）。
 */
@ConfigurationProperties(prefix = "drizzlepal.cache")
@Data
@AllArgsConstructor
public class CacheProperties {

    /** 缓存策略类型（默认 LOCAL）。 */
    private CacheType type;

    /** 默认缓存规格。 */
    private CacheSpec defaultSpec;

    /** 按缓存区域名覆盖的规格。 */
    private Map<String, CacheSpec> specs;

    /** 二级缓存 L1 默认短 TTL（一致性兜底，默认 5 分钟）。 */
    private Duration l1ExpireAfterWrite;

    /** 失效广播频道（默认 {@code drizzlepal:cache:invalidate}）。 */
    private String invalidationChannel;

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
     * 补全缺省值的属性副本。
     *
     * @return 规整后的属性
     */
    public CacheProperties normalized() {
        return new CacheProperties(type == null ? CacheType.LOCAL : type,
                defaultSpec == null ? new CacheSpec(null, null, null, null) : defaultSpec,
                specs == null ? Map.of() : specs,
                l1ExpireAfterWrite == null ? Duration.ofMinutes(5) : l1ExpireAfterWrite,
                invalidationChannel == null || invalidationChannel.isBlank()
                        ? "drizzlepal:cache:invalidate"
                        : invalidationChannel);
    }

}
