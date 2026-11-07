package com.drizzlepal.commons.cache.twolevel;

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import com.drizzlepal.commons.cache.api.Cache;
import com.drizzlepal.commons.cache.api.CacheStats;
import com.drizzlepal.commons.cache.local.LocalCache;
import com.drizzlepal.commons.cache.message.CacheInvalidationMessage;
import com.drizzlepal.commons.cache.message.CacheInvalidationPublisher;
import com.drizzlepal.commons.cache.redis.RedisCache;

/**
 * 二级缓存实现：L1=本地缓存（短 TTL），L2=远程 Redis 缓存。
 * <p>
 * 读：L1 → L2（命中回填 L1）→ 空；写/删：L2 与 L1 同步操作后广播失效消息， 其它实例收到后仅失效各自 L1，保证最终一致（毫秒级窗口由
 * L1 短 TTL 兜底）。
 * </p>
 */
public class TwoLevelCache implements Cache {

    /**
     * 缓存区域名，与 L1/L2 缓存的名称保持一致。
     */
    private final String name;

    /**
     * 一级本地缓存（L1），短 TTL，优先读取。
     */
    private final LocalCache level1;

    /**
     * 二级远程缓存（L2），Redis 缓存，L1 未命中时回源。
     */
    private final RedisCache level2;

    /**
     * 失效广播发布器，用于向其它实例广播 L1 失效消息。
     */
    private final CacheInvalidationPublisher publisher;

    /**
     * 本实例标识，用于忽略发送方为本实例的广播消息。
     */
    private final String selfId;

    /**
     * 构造二级缓存。
     *
     * @param name
     *        缓存区域名
     * @param level1
     *        一级本地缓存（L1）
     * @param level2
     *        二级远程缓存（L2）
     * @param publisher
     *        失效广播发布器
     * @param selfId
     *        本实例标识
     */
    public TwoLevelCache(String name, LocalCache level1, RedisCache level2, CacheInvalidationPublisher publisher,
            String selfId) {
        this.name = name;
        this.level1 = level1;
        this.level2 = level2;
        this.publisher = publisher;
        this.selfId = selfId;
    }

    /**
     * 处理其它实例发来的失效广播（由监听器回调）。
     *
     * @param message
     *        失效消息
     */
    public void onInvalidation(CacheInvalidationMessage message) {
        if (selfId.equals(message.getSenderId()) || !name().equals(message.getCacheName())) {
            return;
        }
        if (message.getClearAll()) {
            level1.clear();
            return;
        }
        level1.evict(message.getKey());
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public <T> Optional<T> get(String key, Class<T> type) {
        Optional<T> local = level1.get(key, type);
        if (local.isPresent()) {
            return local;
        }
        Optional<T> remote = level2.get(key, type);
        remote.ifPresent(value -> level1.put(key, value, null));
        return remote;
    }

    @Override
    public <T> Optional<T> get(String key, Class<T> type, Supplier<T> loader) {
        Optional<T> cached = get(key, type);
        if (cached.isPresent()) {
            return cached;
        }
        // miss 后锁内 double-check（防击穿：同 key 只回源一次，回源写回 L2 并回填 L1）
        synchronized (internedMonitor(key)) {
            cached = get(key, type);
            if (cached.isPresent()) {
                return cached;
            }
            T value = loader.get();
            if (value == null) {
                return Optional.empty();
            }
            put(key, value, null);
            return Optional.of(value);
        }
    }

    @Override
    public <T> Optional<T> refresh(String key, Class<T> type, Supplier<T> loader) {
        java.util.Objects.requireNonNull(loader, "loader 不能为空");
        synchronized (internedMonitor(key)) {
            T value = loader.get();
            if (value == null) {
                evict(key);
                return Optional.empty();
            }
            put(key, value, null);
            return Optional.of(value);
        }
    }

    @Override
    public void put(String key, Object value, Duration ttl) {
        level2.put(key, value, ttl);
        if (value == null) {
            level1.evict(key);
        } else {
            level1.put(key, value, null);
        }
        publisher.publish(new CacheInvalidationMessage(name(), key, false, selfId));
    }

    @Override
    public void evict(String key) {
        level2.evict(key);
        level1.evict(key);
        publisher.publish(new CacheInvalidationMessage(name(), key, false, selfId));
    }

    @Override
    public void clear() {
        level2.clear();
        level1.clear();
        publisher.publish(new CacheInvalidationMessage(name(), null, true, selfId));
    }

    @Override
    public CacheStats stats() {
        CacheStats l1 = level1.stats();
        CacheStats l2 = level2.stats();
        return new CacheStats(l1.getHitCount() + l2.getHitCount(), l1.getMissCount() + l2.getMissCount(),
                l1.getEvictionCount() + l2.getEvictionCount(), l1.getLoadSuccessCount() + l2.getLoadSuccessCount(),
                l1.getLoadFailureCount() + l2.getLoadFailureCount());
    }

    /**
     * 一级本地缓存（供监控/运维探查）。
     *
     * @return L1 缓存
     */
    public LocalCache level1() {
        return level1;
    }

    /**
     * 二级远程缓存（供监控/运维探查）。
     *
     * @return L2 缓存
     */
    public RedisCache level2() {
        return level2;
    }

    /**
     * 按 key 互斥的监视器池，用于同 key 并发回源时只允许一次回源（防击穿）。
     */
    private final ConcurrentHashMap<String, Object> monitors = new ConcurrentHashMap<>();

    private Object internedMonitor(String key) {
        return monitors.computeIfAbsent(key, unused -> new Object());
    }

}
