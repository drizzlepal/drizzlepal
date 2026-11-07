package com.drizzlepal.commons.cache.twolevel;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

import com.drizzlepal.commons.cache.api.Cache;
import com.drizzlepal.commons.cache.api.CacheManager;
import com.drizzlepal.commons.cache.local.LocalCache;
import com.drizzlepal.commons.cache.local.LocalCacheConfig;
import com.drizzlepal.commons.cache.message.CacheInvalidationListener;
import com.drizzlepal.commons.cache.message.CacheInvalidationPublisher;
import com.drizzlepal.commons.cache.redis.RedisCache;
import com.drizzlepal.commons.cache.redis.RedisCacheManager;

/**
 * 二级缓存管理器：L1 按本地规格（短 TTL）创建，L2 复用远程缓存管理器； 注册 Pub/Sub 监听实现跨实例 L1 失效传播。
 */
public class TwoLevelCacheManager implements CacheManager {

    /**
     * 远程缓存管理器（L2），用于创建和复用 RedisCache 实例。
     */
    private final RedisCacheManager level2Manager;

    /**
     * Redis 模板，key 为 String，value 为 byte[]，用于 Pub/Sub 与 Redis 操作。
     */
    private final RedisTemplate<String, byte[]> redisTemplate;

    /**
     * L1 默认缓存规格，未命中自定义规格的区域时使用。
     */
    private final LocalCacheConfig level1DefaultConfig;

    /**
     * L1 按区域名覆盖的缓存规格映射，key 为区域名。
     */
    private final Map<String, LocalCacheConfig> level1Specs;

    /**
     * 失效广播发布器，用于向其它实例广播 L1 失效消息。
     */
    private final CacheInvalidationPublisher publisher;

    /**
     * Redis 消息监听容器，用于订阅失效广播频道。
     */
    private final RedisMessageListenerContainer listenerContainer;

    /**
     * 本实例标识（随机 UUID），用于忽略发送方为本实例的广播消息。
     */
    private final String selfId = UUID.randomUUID().toString();

    /**
     * 按区域名缓存的 TwoLevelCache 实例池，用于复用已创建的缓存。
     */
    private final ConcurrentHashMap<String, TwoLevelCache> caches = new ConcurrentHashMap<>();

    /**
     * 构造二级缓存管理器并订阅失效广播频道。
     *
     * @param level2Manager
     *        远程缓存管理器（L2）
     * @param redisTemplate
     *        Redis 模板
     * @param listenerContainer
     *        Redis 消息监听容器
     * @param level1DefaultConfig
     *        L1 默认规格
     * @param level1Specs
     *        L1 按区域名覆盖规格
     * @param channel
     *        失效广播频道
     */
    public TwoLevelCacheManager(RedisCacheManager level2Manager, RedisTemplate<String, byte[]> redisTemplate,
            RedisMessageListenerContainer listenerContainer, LocalCacheConfig level1DefaultConfig,
            Map<String, LocalCacheConfig> level1Specs, String channel) {
        this.level2Manager = level2Manager;
        this.redisTemplate = redisTemplate;
        this.listenerContainer = listenerContainer;
        this.level1DefaultConfig = level1DefaultConfig;
        this.level1Specs = level1Specs == null ? Map.of() : level1Specs;
        this.publisher = new CacheInvalidationPublisher(redisTemplate, channel);
        CacheInvalidationListener listener = new CacheInvalidationListener(redisTemplate, selfId, message -> {
            Cache cache = caches.get(message.getCacheName());
            if (cache instanceof TwoLevelCache twoLevelCache) {
                twoLevelCache.onInvalidation(message);
            }
        });
        listenerContainer.addMessageListener(listener,
                new org.springframework.data.redis.listener.ChannelTopic(channel));
    }

    @Override
    public Cache getCache(String name) {
        return caches.computeIfAbsent(name, cacheName -> {
            LocalCacheConfig localConfig = level1Specs.getOrDefault(cacheName, level1DefaultConfig);
            LocalCache level1 = new LocalCache(new LocalCacheConfig(cacheName, localConfig.getCapacity(),
                    localConfig.getExpireAfterWrite(), localConfig.getExpireAfterAccess(), localConfig.getPolicy()));
            RedisCache level2 = (RedisCache) level2Manager.getCache(cacheName);
            return new TwoLevelCache(cacheName, level1, level2, publisher, selfId);
        });
    }

    @Override
    public Collection<String> cacheNames() {
        return caches.keySet();
    }

}
