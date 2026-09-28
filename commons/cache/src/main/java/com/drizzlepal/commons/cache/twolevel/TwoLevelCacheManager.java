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
 * 二级缓存管理器：L1 按本地规格（短 TTL）创建，L2 复用远程缓存管理器；
 * 注册 Pub/Sub 监听实现跨实例 L1 失效传播。
 */
public class TwoLevelCacheManager implements CacheManager {

    private final RedisCacheManager level2Manager;

    private final RedisTemplate<String, byte[]> redisTemplate;

    private final LocalCacheConfig level1DefaultConfig;

    private final Map<String, LocalCacheConfig> level1Specs;

    private final CacheInvalidationPublisher publisher;

    private final RedisMessageListenerContainer listenerContainer;

    private final String selfId = UUID.randomUUID().toString();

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
            Cache cache = caches.get(message.cacheName());
            if (cache instanceof TwoLevelCache twoLevelCache) {
                twoLevelCache.onInvalidation(message);
            }
        });
        listenerContainer.addMessageListener(listener, new org.springframework.data.redis.listener.ChannelTopic(
                channel));
    }

    @Override
    public Cache getCache(String name) {
        return caches.computeIfAbsent(name, cacheName -> {
            LocalCacheConfig localConfig = level1Specs.getOrDefault(cacheName, level1DefaultConfig);
            LocalCache level1 = new LocalCache(
                    new LocalCacheConfig(cacheName, localConfig.capacity(), localConfig.expireAfterWrite(),
                            localConfig.expireAfterAccess(), localConfig.policy()));
            RedisCache level2 = (RedisCache) level2Manager.getCache(cacheName);
            return new TwoLevelCache(cacheName, level1, level2, publisher, selfId);
        });
    }

    @Override
    public Collection<String> cacheNames() {
        return caches.keySet();
    }

}
