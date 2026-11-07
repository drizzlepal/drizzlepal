package com.drizzlepal.commons.cache.redis;

import java.io.IOException;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;
import java.util.function.Supplier;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.drizzlepal.commons.cache.api.Cache;
import com.drizzlepal.commons.cache.api.CacheStats;

/**
 * 远程缓存实现（Redis）：值以 JSON 信封序列化（{@code {"t":"类型名","v":值}}）， 兼容时间类型与集合，规避 JDK
 * 序列化与多态白名单问题。
 */
public class RedisCache implements Cache {

    /** 失效广播频道。 */
    public static final String INVALIDATION_CHANNEL = "drizzlepal:cache:invalidate";

    /**
     * 远程缓存规格（名称、键前缀、默认 TTL 等）。
     */
    private final RedisCacheConfig config;

    /**
     * Redis 模板，key 为 String，value 为 byte[]。
     */
    private final org.springframework.data.redis.core.RedisTemplate<String, byte[]> redisTemplate;

    /**
     * JSON 对象映射器，用于值的序列化与反序列化。
     */
    private final ObjectMapper objectMapper;

    /**
     * 缓存命中次数计数器。
     */
    private final LongAdder hits = new LongAdder();

    /**
     * 缓存未命中次数计数器。
     */
    private final LongAdder misses = new LongAdder();

    /**
     * 回源加载成功次数计数器。
     */
    private final AtomicLong loadSuccess = new AtomicLong();

    /**
     * 回源加载失败次数计数器。
     */
    private final AtomicLong loadFailure = new AtomicLong();

    /**
     * 构造远程缓存。
     *
     * @param config
     *        远程缓存规格
     * @param redisTemplate
     *        Redis 模板（key=String，value=byte[]）
     */
    public RedisCache(RedisCacheConfig config,
            org.springframework.data.redis.core.RedisTemplate<String, byte[]> redisTemplate) {
        this.config = config;
        this.redisTemplate = redisTemplate;
        this.objectMapper = new ObjectMapper().registerModule(new JavaTimeModule())
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    }

    @Override
    public String name() {
        return config.getName();
    }

    @Override
    public <T> Optional<T> get(String key, Class<T> type) {
        try {
            byte[] payload = redisTemplate.opsForValue().get(config.fullKey(key));
            if (payload == null) {
                misses.increment();
                return Optional.empty();
            }
            hits.increment();
            return Optional.of(deserialize(payload, type));
        } catch (IOException | RuntimeException ex) {
            // 反序列化失败按未命中处理，避免脏数据阻断业务
            misses.increment();
            evict(key);
            return Optional.empty();
        }
    }

    @Override
    public <T> Optional<T> get(String key, Class<T> type, Supplier<T> loader) {
        Optional<T> cached = get(key, type);
        if (cached.isPresent()) {
            return cached;
        }
        // miss 后锁内 double-check：并发加载者可能已完成回填（防击穿：同 key 只回源一次）
        synchronized (internedMonitor(key)) {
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
        synchronized (internedMonitor(key)) {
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
    public void put(String key, Object value, Duration ttl) {
        if (value == null) {
            evict(key);
            return;
        }
        try {
            byte[] payload = objectMapper.writeValueAsBytes(envelope(value));
            Duration effective = ttl != null ? ttl : config.getDefaultTtl();
            if (effective != null && !effective.isNegative() && !effective.isZero()) {
                redisTemplate.opsForValue().set(config.fullKey(key), payload, effective);
            } else {
                redisTemplate.opsForValue().set(config.fullKey(key), payload);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("缓存值序列化失败: " + key, ex);
        }
    }

    @Override
    public void evict(String key) {
        redisTemplate.delete(config.fullKey(key));
    }

    @Override
    public void clear() {
        Set<String> keys = redisTemplate.keys(config.getKeyPrefix() + config.getName() + ":*");
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }

    @Override
    public CacheStats stats() {
        return new CacheStats(hits.sum(), misses.sum(), 0, loadSuccess.get(), loadFailure.get());
    }

    private ObjectNode envelope(Object value) {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("t", value.getClass().getName());
        node.set("v", objectMapper.valueToTree(value));
        return node;
    }

    @SuppressWarnings("unchecked")
    private <T> T deserialize(byte[] payload, Class<T> type) throws IOException {
        ObjectNode node = (ObjectNode) objectMapper.readTree(payload);
        String className = node.path("t").asText("");
        if (type != null && type.getName().equals(className)) {
            return objectMapper.treeToValue(node.path("v"), type);
        }
        if (type != null) {
            throw new IllegalArgumentException("缓存值类型不匹配: 期望 " + type.getName() + " 实际 " + className);
        }
        try {
            Class<?> resolved = Class.forName(className);
            return (T) objectMapper.treeToValue(node.path("v"), resolved);
        } catch (ClassNotFoundException ex) {
            throw new IOException("缓存值类型不可解析: " + className, ex);
        }
    }

    /**
     * 按 key 互斥的监视器池，用于同 key 并发回源时只允许一次回源（防击穿）。
     */
    private final ConcurrentHashMap<String, Object> monitors = new ConcurrentHashMap<>();

    private Object internedMonitor(String key) {
        return monitors.computeIfAbsent(key, unused -> new Object());
    }

}
