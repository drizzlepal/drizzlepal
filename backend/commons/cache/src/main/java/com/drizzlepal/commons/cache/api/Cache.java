package com.drizzlepal.commons.cache.api;

import java.time.Duration;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * 缓存实例接口：以名字区分缓存区域，单个实例内 key 全局唯一。
 * <p>
 * 实现类须保证线程安全；value 允许为 null 判定以 Optional 表达，避免缓存 null 语义歧义。
 * </p>
 */
public interface Cache {

    /**
     * 缓存区域名。
     *
     * @return 区域名
     */
    String name();

    /**
     * 读取缓存值。
     *
     * @param key
     *        缓存键
     * @param type
     *        期望值类型（用于二级缓存反序列化校验，可为 null 表示不校验）
     * @param <T>
     *        值类型
     * @return 命中返回值，未命中（或已过期）返回 {@link Optional#empty()}
     */
    <T> Optional<T> get(String key, Class<T> type);

    /**
     * 读取缓存值，未命中时以 loader 加载并回填（含过期/未命中的正常回填路径）。
     * <p>
     * 同一实例内同 key 的并发加载须串行化，防止缓存击穿放大回源次数； 刷新动作由具体缓存策略实现（本地写回本地、Redis 写回远程、二级缓存写回
     * L2 并回填 L1）。
     * </p>
     *
     * @param key
     *        缓存键
     * @param type
     *        期望值类型（可为 null 表示不校验）
     * @param loader
     *        回源加载器，返回 null 表示不缓存
     * @param <T>
     *        值类型
     * @return 命中值或加载值
     */
    <T> Optional<T> get(String key, Class<T> type, Supplier<T> loader);

    /**
     * 主动刷新缓存：无论当前是否存在，执行 loader 并将结果写入本策略存储。
     * <p>
     * 刷新动作由具体缓存策略实现；loader 返回 null 表示移除缓存。
     * </p>
     *
     * @param key
     *        缓存键
     * @param type
     *        期望值类型（可为 null 表示不校验）
     * @param loader
     *        刷新加载器
     * @param <T>
     *        值类型
     * @return 刷新后的值
     */
    <T> Optional<T> refresh(String key, Class<T> type, Supplier<T> loader);

    /**
     * 写入缓存值。
     *
     * @param key
     *        缓存键
     * @param value
     *        缓存值（null 表示删除语义，等价 {@link #evict(String)}）
     * @param ttl
     *        过期时间，null 表示使用缓存实例默认 TTL
     */
    void put(String key, Object value, Duration ttl);

    /**
     * 写入缓存值，使用默认 TTL。
     *
     * @param key
     *        缓存键
     * @param value
     *        缓存值
     */
    default void put(String key, Object value) {
        put(key, value, null);
    }

    /**
     * 失效单个缓存键。
     *
     * @param key
     *        缓存键
     */
    void evict(String key);

    /**
     * 清空当前缓存区域。
     */
    void clear();

    /**
     * 统计快照。
     *
     * @return 当前统计
     */
    CacheStats stats();

}
