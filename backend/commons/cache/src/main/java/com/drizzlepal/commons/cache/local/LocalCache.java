package com.drizzlepal.commons.cache.local;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

import com.drizzlepal.commons.cache.api.Cache;
import com.drizzlepal.commons.cache.api.CacheStats;
import com.drizzlepal.commons.cache.eviction.EvictionStrategy;
import com.drizzlepal.commons.cache.eviction.EvictionStrategyFactory;

/**
 * 本地缓存实现：{@link ConcurrentHashMap} 存储 + 惰性过期 + 容量触发策略化淘汰。
 * <p>
 * 读路径无锁（过期判断在读取时进行）；容量淘汰与同 key 回源加载在锁内串行； 访问热度更新（LRU/LFU）在命中时尽力执行。
 * </p>
 */
public class LocalCache implements Cache {

    /**
     * 缓存规格（容量、过期时间、淘汰策略等）。
     */
    private final LocalCacheConfig config;

    /**
     * 缓存淘汰策略实例（LRU/LFU/FIFO/TTL 之一）。
     */
    private final EvictionStrategy strategy;

    /**
     * 缓存存储，key 为缓存键，value 为条目 Entry。
     */
    private final ConcurrentMap<String, Entry> store = new ConcurrentHashMap<>();

    /**
     * 缓存命中次数计数器。
     */
    private final LongAdder hits = new LongAdder();

    /**
     * 缓存未命中次数计数器。
     */
    private final LongAdder misses = new LongAdder();

    /**
     * 缓存淘汰次数计数器。
     */
    private final LongAdder evictions = new LongAdder();

    /**
     * 回源加载成功次数计数器。
     */
    private final AtomicLong loadSuccess = new AtomicLong();

    /**
     * 回源加载失败次数计数器。
     */
    private final AtomicLong loadFailure = new AtomicLong();

    /**
     * 容量淘汰操作的互斥锁，保证淘汰与同 key 回源串行。
     */
    private final ReentrantLock evictionLock = new ReentrantLock();

    /**
     * 构造本地缓存。
     *
     * @param config
     *        缓存规格
     */
    public LocalCache(LocalCacheConfig config) {
        this.config = config;
        this.strategy = EvictionStrategyFactory.create(config.getPolicy());
    }

    @Override
    public String name() {
        return config.getName();
    }

    @Override
    public <T> Optional<T> get(String key, Class<T> type) {
        Entry entry = store.get(key);
        if (entry == null) {
            misses.increment();
            return Optional.empty();
        }
        if (entry.isExpired()) {
            removeInternal(key, entry);
            misses.increment();
            return Optional.empty();
        }
        hits.increment();
        touch(key, entry);
        return Optional.of(cast(entry.value, type));
    }

    @Override
    public <T> Optional<T> get(String key, Class<T> type, Supplier<T> loader) {
        Optional<T> cached = get(key, type);
        if (cached.isPresent()) {
            return cached;
        }
        // miss 后锁内 double-check：并发加载者可能已完成回填（防击穿：同 key 只回源一次）
        synchronized (keyMonitor(key)) {
            cached = get(key, type);
            if (cached.isPresent()) {
                return cached;
            }
            try {
                T value = loader.get();
                loadSuccess.incrementAndGet();
                if (value == null) {
                    return Optional.empty();
                }
                put(key, value, null);
                return Optional.of(value);
            } catch (RuntimeException ex) {
                loadFailure.incrementAndGet();
                throw ex;
            }
        }
    }

    @Override
    public <T> Optional<T> refresh(String key, Class<T> type, Supplier<T> loader) {
        Objects.requireNonNull(loader, "loader 不能为空");
        Object monitor = keyMonitor(key);
        synchronized (monitor) {
            try {
                T value = loader.get();
                loadSuccess.incrementAndGet();
                if (value == null) {
                    evict(key);
                    return Optional.empty();
                }
                put(key, value, null);
                return Optional.of(value);
            } catch (RuntimeException ex) {
                loadFailure.incrementAndGet();
                throw ex;
            }
        }
    }

    @Override
    public void put(String key, Object value, java.time.Duration ttl) {
        if (value == null) {
            evict(key);
            return;
        }
        long expireAt = resolveExpireAt(ttl);
        Entry previous = store.put(key, new Entry(value, expireAt));
        if (previous != null) {
            strategy.onRemove(key);
        }
        strategy.onPut(key, expireAt);
        evictForCapacity();
    }

    @Override
    public void evict(String key) {
        Entry removed = store.remove(key);
        if (removed != null) {
            strategy.onRemove(key);
        }
    }

    @Override
    public void clear() {
        for (String key : store.keySet()) {
            Entry removed = store.remove(key);
            if (removed != null) {
                strategy.onRemove(key);
            }
        }
    }

    @Override
    public CacheStats stats() {
        return new CacheStats(hits.sum(), misses.sum(), evictions.sum(), loadSuccess.get(), loadFailure.get());
    }

    /**
     * 当前条目数（含可能未过期判断的近似值）。
     *
     * @return 条目数
     */
    public int size() {
        return store.size();
    }

    private long resolveExpireAt(java.time.Duration ttl) {
        long expireAt = 0L;
        java.time.Duration write = ttl != null ? ttl : config.getExpireAfterWrite();
        if (write != null) {
            expireAt = System.currentTimeMillis() + write.toMillis();
        }
        return expireAt;
    }

    private void touch(String key, Entry entry) {
        java.time.Duration access = config.getExpireAfterAccess();
        if (access != null) {
            long accessExpireAt = System.currentTimeMillis() + access.toMillis();
            if (accessExpireAt > entry.expireAtMillis) {
                entry.expireAtMillis = accessExpireAt;
            }
        }
        strategy.onAccess(key);
    }

    private void evictForCapacity() {
        if (strategy.size() <= config.getCapacity()) {
            return;
        }
        evictionLock.lock();
        try {
            while (strategy.size() > config.getCapacity()) {
                String candidate = strategy.evictCandidate();
                if (candidate == null) {
                    break;
                }
                if (store.remove(candidate) != null) {
                    evictions.increment();
                }
                strategy.onRemove(candidate);
            }
        } finally {
            evictionLock.unlock();
        }
    }

    private void removeInternal(String key, Entry entry) {
        if (store.remove(key, entry)) {
            strategy.onRemove(key);
        }
    }

    private Object keyMonitor(String key) {
        return internedMonitor.computeIfAbsent(key, unused -> new Object());
    }

    /**
     * 按 key 互斥的监视器池，用于同 key 并发回源时只允许一次回源（防击穿）。
     */
    private final ConcurrentMap<String, Object> internedMonitor = new ConcurrentHashMap<>();

    @SuppressWarnings("unchecked")
    private static <T> T cast(Object value, Class<T> type) {
        if (type == null || type.isInstance(value)) {
            return (T) value;
        }
        throw new IllegalArgumentException("缓存值类型不匹配: 期望 " + type.getName() + " 实际 " + value.getClass().getName());
    }

    private static final class Entry {

        /**
         * 缓存存储的值。
         */
        private final Object value;

        /**
         * 条目过期时刻（毫秒时间戳），0 表示不过期。
         */
        private volatile long expireAtMillis;

        private Entry(Object value, long expireAtMillis) {
            this.value = value;
            this.expireAtMillis = expireAtMillis;
        }

        private boolean isExpired() {
            return expireAtMillis > 0 && System.currentTimeMillis() >= expireAtMillis;
        }

    }

}
