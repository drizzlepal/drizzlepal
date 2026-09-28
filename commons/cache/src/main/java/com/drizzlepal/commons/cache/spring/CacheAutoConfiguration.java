package com.drizzlepal.commons.cache.spring;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import com.drizzlepal.commons.cache.api.CacheManager;
import com.drizzlepal.commons.cache.eviction.EvictionPolicy;
import com.drizzlepal.commons.cache.local.LocalCacheConfig;
import com.drizzlepal.commons.cache.local.LocalCacheManager;
import com.drizzlepal.commons.cache.redis.RedisCacheConfig;
import com.drizzlepal.commons.cache.redis.RedisCacheManager;
import com.drizzlepal.commons.cache.spring.CacheProperties.CacheType;
import com.drizzlepal.commons.cache.spring.CacheProperties.Spec;
import com.drizzlepal.commons.cache.twolevel.TwoLevelCacheManager;

/**
 * 缓存自动装配：按 {@code drizzlepal.cache.type} 装配 LOCAL / REDIS / TWO_LEVEL 三种缓存管理器。
 * <p>REDIS/TWO_LEVEL 需要 classpath 存在 spring-data-redis 且容器内提供
 * {@link RedisConnectionFactory}，否则回退 LOCAL。</p>
 */
@AutoConfiguration
@EnableConfigurationProperties(CacheProperties.class)
public class CacheAutoConfiguration {

    /**
     * 缓存专用 Redis 模板（key=String，value=byte[]），仅远程策略使用。
     *
     * @param connectionFactory
     *        Redis 连接工厂（由使用方提供）
     * @return Redis 模板
     */
    @Bean(name = "cacheRedisTemplate")
    @ConditionalOnClass(RedisTemplate.class)
    @ConditionalOnBean(RedisConnectionFactory.class)
    @ConditionalOnMissingBean(name = "cacheRedisTemplate")
    public RedisTemplate<String, byte[]> cacheRedisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, byte[]> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        template.setKeySerializer(new StringRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(RedisSerializer.byteArray());
        template.setHashValueSerializer(RedisSerializer.byteArray());
        template.afterPropertiesSet();
        return template;
    }

    /**
     * 缓存失效广播监听容器（仅远程策略使用）。
     *
     * @param connectionFactory
     *        Redis 连接工厂
     * @return 监听容器
     */
    @Bean(name = "cacheMessageListenerContainer")
    @ConditionalOnClass(RedisTemplate.class)
    @ConditionalOnBean(RedisConnectionFactory.class)
    @ConditionalOnMissingBean(name = "cacheMessageListenerContainer")
    public RedisMessageListenerContainer cacheMessageListenerContainer(RedisConnectionFactory connectionFactory) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        return container;
    }

    /**
     * 缓存管理器（项目统一入口）：创建后自动执行全部 {@link com.drizzlepal.commons.cache.api.CacheWarmer} 预热。
     *
     * @param properties
     *        缓存配置属性
     * @param cacheRedisTemplate
     *        缓存 Redis 模板（远程策略需要）
     * @param cacheMessageListenerContainer
     *        失效广播监听容器（二级策略需要）
     * @param warmers
     *        使用方注册的缓存预热实现
     * @return 缓存管理器
     */
    @Bean
    @ConditionalOnMissingBean(CacheManager.class)
    public CacheManager cacheManager(CacheProperties properties,
            ObjectProvider<RedisTemplate<String, byte[]>> cacheRedisTemplate,
            ObjectProvider<RedisMessageListenerContainer> cacheMessageListenerContainer,
            ObjectProvider<com.drizzlepal.commons.cache.api.CacheWarmer> warmers) {
        CacheProperties normalized = properties.normalized();
        CacheType type = normalized.type();
        RedisTemplate<String, byte[]> template = cacheRedisTemplate.getIfAvailable();
        if ((type == CacheType.REDIS || type == CacheType.TWO_LEVEL) && template == null) {
            // Redis 不可用（无连接工厂/无依赖）时回退本地缓存
            type = CacheType.LOCAL;
        }
        if (type == CacheType.TWO_LEVEL && cacheMessageListenerContainer.getIfAvailable() == null) {
            // 失效广播容器缺失时退化为纯 Redis 缓存
            type = CacheType.REDIS;
        }
        CacheManager cacheManager = switch (type) {
            case LOCAL -> localCacheManager(normalized);
            case REDIS -> new RedisCacheManager(template, redisDefaultConfig(normalized), redisSpecs(normalized));
            case TWO_LEVEL -> twoLevelCacheManager(normalized, template,
                    cacheMessageListenerContainer.getIfAvailable());
        };
        warmCaches(cacheManager, warmers.stream().toList());
        return cacheManager;
    }

    /**
     * 执行缓存预热：按 order 升序调用使用方注册的预热实现。
     *
     * @param cacheManager
     *        缓存管理器
     * @param warmers
     *        预热实现集合
     */
    void warmCaches(CacheManager cacheManager,
            java.util.List<com.drizzlepal.commons.cache.api.CacheWarmer> warmers) {
        for (com.drizzlepal.commons.cache.api.CacheWarmer warmer : warmers.stream()
                .sorted(java.util.Comparator.comparingInt(com.drizzlepal.commons.cache.api.CacheWarmer::order))
                .toList()) {
            warmer.warm(cacheManager.getCache(warmer.cacheName()));
        }
    }

    /**
     * Spring Cache 适配（支持 @Cacheable/@CacheEvict 注解）。
     *
     * @param cacheManager
     *        项目缓存管理器
     * @return Spring CacheManager
     */
    @Bean
    @ConditionalOnMissingBean(org.springframework.cache.CacheManager.class)
    public SpringCacheManagerAdapter springCacheManagerAdapter(CacheManager cacheManager) {
        return new SpringCacheManagerAdapter(cacheManager);
    }

    private LocalCacheManager localCacheManager(CacheProperties properties) {
        Spec defaultSpec = properties.defaultSpec();
        LocalCacheConfig defaultConfig = new LocalCacheConfig("default", capacity(defaultSpec),
                defaultSpec.expireAfterWrite(), defaultSpec.expireAfterAccess(), policy(defaultSpec));
        Map<String, LocalCacheConfig> specs = new LinkedHashMap<>();
        properties.specs().forEach((name, spec) -> specs.put(name, new LocalCacheConfig(name, capacity(spec),
                spec.expireAfterWrite(), spec.expireAfterAccess(), policy(spec))));
        return new LocalCacheManager(defaultConfig, specs);
    }

    private TwoLevelCacheManager twoLevelCacheManager(CacheProperties properties,
            RedisTemplate<String, byte[]> template, RedisMessageListenerContainer container) {
        Map<String, LocalCacheConfig> level1Specs = new LinkedHashMap<>();
        properties.specs().forEach((name, spec) -> level1Specs.put(name, new LocalCacheConfig(name, capacity(spec),
                spec.expireAfterWrite(), spec.expireAfterAccess(), policy(spec))));
        return new TwoLevelCacheManager(new RedisCacheManager(template, redisDefaultConfig(properties),
                redisSpecs(properties)), template, container,
                level1Config(properties), level1Specs, properties.invalidationChannel());
    }

    private LocalCacheConfig level1Config(CacheProperties properties) {
        Spec defaultSpec = properties.defaultSpec();
        return new LocalCacheConfig("l1", capacity(defaultSpec), properties.l1ExpireAfterWrite(),
                defaultSpec.expireAfterAccess(), policy(defaultSpec));
    }

    private RedisCacheConfig redisDefaultConfig(CacheProperties properties) {
        return new RedisCacheConfig("default", RedisCacheConfig.DEFAULT_KEY_PREFIX,
                properties.defaultSpec().expireAfterWrite());
    }

    private Map<String, RedisCacheConfig> redisSpecs(CacheProperties properties) {
        Map<String, RedisCacheConfig> specs = new LinkedHashMap<>();
        properties.specs().forEach((name, spec) -> specs.put(name, new RedisCacheConfig(name,
                RedisCacheConfig.DEFAULT_KEY_PREFIX, spec.expireAfterWrite())));
        return specs;
    }

    private int capacity(Spec spec) {
        return spec.capacity() == null ? LocalCacheConfig.DEFAULT_CAPACITY : spec.capacity();
    }

    private EvictionPolicy policy(Spec spec) {
        return spec.evictionPolicy() == null ? LocalCacheConfig.DEFAULT_POLICY : spec.evictionPolicy();
    }

}
