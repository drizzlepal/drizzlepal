package com.drizzlepal.commons.cache.spring;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;

import com.drizzlepal.commons.cache.api.CacheManager;
import com.drizzlepal.commons.cache.api.CacheWarmer;
import com.drizzlepal.commons.cache.eviction.EvictionPolicy;
import com.drizzlepal.commons.cache.local.LocalCacheConfig;
import com.drizzlepal.commons.cache.local.LocalCacheManager;
import com.drizzlepal.commons.cache.redis.RedisCacheConfig;

/**
 * 缓存自动装配入口：按 {@code drizzlepal.cache.type} 解析结果从 {@link CacheManagerFactory}
 * 集合中选择工厂创建缓存管理器。解析规则：
 * <ul>
 * <li>显式配置优先；</li>
 * <li>未配置时 microservice profile → TWO_LEVEL，单体 → LOCAL。</li>
 * </ul>
 * 工厂 create 返回 null（如 Redis 不可用）时继续尝试后续工厂，最终由本地兜底工厂承接。
 */
@AutoConfiguration
@EnableConfigurationProperties(CacheProperties.class)
public class CacheAutoConfiguration {

    /** 兜底工厂排序值。 */
    public static final int FALLBACK_ORDER = Ordered.LOWEST_PRECEDENCE;

    /**
     * 缓存管理器：解析策略类型后由工厂创建。
     *
     * @param properties
     *        缓存配置属性
     * @param environment
     *        环境（读取 active profiles 判断启动形态）
     * @param factories
     *        缓存策略工厂集合
     * @return 缓存管理器
     */
    @Bean
    @ConditionalOnMissingBean(CacheManager.class)
    public CacheManager cacheManager(CacheProperties properties, org.springframework.core.env.Environment environment,
            List<CacheManagerFactory> factories) {
        CacheProperties normalized = properties.normalized();
        String configured = environment.getProperty("drizzlepal.cache.type");
        boolean microservice = List.of(environment.getActiveProfiles()).contains("microservice");
        String resolved = configured != null && !configured.isBlank()
                ? configured
                : (microservice ? CacheProperties.CacheType.TWO_LEVEL.name() : CacheProperties.CacheType.LOCAL.name());
        List<CacheManagerFactory> ordered = factories.stream()
                .sorted(Comparator.comparingInt(CacheManagerFactory::getOrder)).toList();
        for (CacheManagerFactory factory : ordered) {
            if (factory.supports(resolved)) {
                CacheManager created = factory.create(normalized);
                if (created != null) {
                    return created;
                }
            }
        }
        throw new IllegalStateException("未找到可用的缓存策略工厂: " + resolved);
    }

    /**
     * 本地缓存工厂（type=LOCAL）。
     *
     * @return 本地缓存工厂
     */
    @Bean
    @ConditionalOnMissingBean(name = "localCacheManagerFactory")
    public CacheManagerFactory localCacheManagerFactory() {
        return new CacheManagerFactory() {

            @Override
            public boolean supports(String type) {
                return "LOCAL".equalsIgnoreCase(type);
            }

            @Override
            public int getOrder() {
                return 0;
            }

            @Override
            public CacheManager create(CacheProperties properties) {
                CacheProperties normalized = properties.normalized();
                CacheSpec defaultSpec = normalized.getDefaultSpec();
                LocalCacheConfig defaultConfig = new LocalCacheConfig("default", capacity(defaultSpec),
                        defaultSpec.getExpireAfterWrite(), defaultSpec.getExpireAfterAccess(), policy(defaultSpec));
                Map<String, LocalCacheConfig> specs = new LinkedHashMap<>();
                normalized.getSpecs().forEach((name, spec) -> specs.put(name, new LocalCacheConfig(name, capacity(spec),
                        spec.getExpireAfterWrite(), spec.getExpireAfterAccess(), policy(spec))));
                return new LocalCacheManager(defaultConfig, specs);
            }

        };
    }

    /**
     * 本地缓存兜底工厂：resolved 类型无任何工厂可用（如 Redis 不可用）时承接。
     *
     * @return 本地缓存兜底工厂
     */
    @Bean
    @ConditionalOnMissingBean(name = "localCacheFallbackManagerFactory")
    public CacheManagerFactory localCacheFallbackManagerFactory() {
        return new CacheManagerFactory() {

            @Override
            public boolean supports(String type) {
                return true;
            }

            @Override
            public int getOrder() {
                return FALLBACK_ORDER;
            }

            @Override
            public CacheManager create(CacheProperties properties) {
                CacheProperties normalized = properties.normalized();
                CacheSpec defaultSpec = normalized.getDefaultSpec();
                LocalCacheConfig defaultConfig = new LocalCacheConfig("default", capacity(defaultSpec),
                        defaultSpec.getExpireAfterWrite(), defaultSpec.getExpireAfterAccess(), policy(defaultSpec));
                Map<String, LocalCacheConfig> specs = new LinkedHashMap<>();
                normalized.getSpecs().forEach((name, spec) -> specs.put(name, new LocalCacheConfig(name, capacity(spec),
                        spec.getExpireAfterWrite(), spec.getExpireAfterAccess(), policy(spec))));
                return new LocalCacheManager(defaultConfig, specs);
            }

        };
    }

    static int capacity(CacheSpec spec) {
        return spec.getCapacity() == null ? 1024 : spec.getCapacity();
    }

    static EvictionPolicy policy(CacheSpec spec) {
        return spec.getEvictionPolicy() == null ? EvictionPolicy.LRU : spec.getEvictionPolicy();
    }

    static RedisCacheConfig redisDefaultConfig(CacheProperties properties) {
        return new RedisCacheConfig("default", RedisCacheConfig.DEFAULT_KEY_PREFIX,
                properties.getDefaultSpec().getExpireAfterWrite());
    }

    /**
     * 按 settings 归一化后的规格生成 Redis 侧按缓存名规格集合。
     *
     * @param properties
     *        归一化后的缓存配置属性
     * @return 按缓存名规格集合
     */
    static Map<String, RedisCacheConfig> redisSpecs(CacheProperties properties) {
        Map<String, RedisCacheConfig> specs = new LinkedHashMap<>();
        properties.getSpecs().forEach((name, spec) -> specs.put(name,
                new RedisCacheConfig(name, RedisCacheConfig.DEFAULT_KEY_PREFIX, spec.getExpireAfterWrite())));
        return specs;
    }

    /**
     * 缓存预热执行器：缓存管理器就绪后自动调用使用方注册的全部 {@link CacheWarmer}。
     *
     * @param cacheManager
     *        项目缓存管理器
     * @param warmers
     *        预热实现集合
     * @return 预热执行器
     */
    @Bean
    @ConditionalOnBean(CacheManager.class)
    @ConditionalOnMissingBean(CacheWarmersInitializer.class)
    public CacheWarmersInitializer cacheWarmersInitializer(CacheManager cacheManager,
            ObjectProvider<CacheWarmer> warmers) {
        return new CacheWarmersInitializer(cacheManager, warmers.stream().toList());
    }

    /**
     * Spring Cache 适配（支持 @Cacheable/@CacheEvict 注解）。
     *
     * @param cacheManager
     *        项目缓存管理器
     * @return Spring CacheManager
     */
    @Bean
    @ConditionalOnBean(CacheManager.class)
    @ConditionalOnMissingBean(org.springframework.cache.CacheManager.class)
    public SpringCacheManagerAdapter springCacheManagerAdapter(CacheManager cacheManager) {
        return new SpringCacheManagerAdapter(cacheManager);
    }

}
