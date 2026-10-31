package com.drizzlepal.commons.cache.spring;

/**
 * 缓存管理器工厂（SPI）：每种缓存策略提供一个实现（本地 / Redis / 二级 / 其它自定义策略）， 自动装配按
 * {@code drizzlepal.cache.type} 解析结果选择 supports 命中的工厂创建缓存管理器。
 * <p>
 * 实现类注册为 Spring Bean 即可接入；{@code getOrder()} 排序，兜底实现应返回
 * {@link Ordered#LOWEST_PRECEDENCE}； {@code create} 返回 null 表示当前环境不可用（如缺少 Redis
 * 连接），装配会继续尝试后续工厂。
 * </p>
 */
public interface CacheManagerFactory {

    /**
     * 是否支持指定策略类型。
     *
     * @param type
     *        策略类型名（LOCAL / REDIS / TWO_LEVEL，或自定义类型）
     * @return 支持返回 true
     */
    boolean supports(String type);

    /**
     * 工厂排序（小者先匹配；兜底实现应返回 {@link Ordered#LOWEST_PRECEDENCE}）。
     *
     * @return 排序值
     */
    int getOrder();

    /**
     * 创建缓存管理器。
     *
     * @param properties
     *        缓存配置属性（已归一化）
     * @return 缓存管理器；当前环境不可用时返回 null，装配继续尝试后续工厂
     */
    com.drizzlepal.commons.cache.api.CacheManager create(CacheProperties properties);

}
