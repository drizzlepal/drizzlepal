package com.drizzlepal.commons.cache.spring;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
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
import com.drizzlepal.commons.cache.spring.CacheProperties.Spec;
import com.drizzlepal.commons.cache.twolevel.TwoLevelCacheManager;

/**
 * 缓存自动装配：按 {@code drizzlepal.cache.type} 装配 LOCAL / REDIS / TWO_LEVEL 三种缓存管理器。
 * <p>Redis 相关嵌套配置类带类级 {@code @ConditionalOnClass} 保护：classpath 无 spring-data-redis
 * （可选依赖未传递）时整体跳过，不影响 LOCAL 缓存使用。</p>
 */
@AutoConfiguration
@EnableConfigurationProperties(CacheProperties.class)
public class CacheAutoConfiguration {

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

    /** 纯 Redis 缓存装配（type=REDIS）。 */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(RedisTemplate.class)
    @ConditionalOnProperty(name = "drizzlepal.cache.type", havingValue = "REDIS")
    static class RedisCacheConfiguration {

        /**
         * 缓存专用 Redis 模板（key=String，value=byte[]）。
         *
         * @param connectionFactory
         *        Redis 连接工厂（由使用方提供）
         * @return Redis 模板
         */
        @Bean(name = "cacheRedisTemplate")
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
         * 纯 Redis 缓存管理器。
         *
         * @param properties
         *        缓存配置属性
         * @param cacheRedisTemplate
         *        缓存 Redis 模板
         * @return 缓存管理器
         */
        @Bean
        @ConditionalOnBean(name = "cacheRedisTemplate")
        @ConditionalOnMissingBean(CacheManager.class)
        public CacheManager redisCacheManager(CacheProperties properties,
                RedisTemplate<String, byte[]> cacheRedisTemplate) {
            CacheProperties normalized = properties.normalized();
            return new RedisCacheManager(cacheRedisTemplate, redisDefaultConfig(normalized),
                    redisSpecs(normalized));
        }

    }

    /** 二级缓存装配（type=TWO_LEVEL；L1=本地短 TTL，L2=Redis + 失效广播）。 */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(RedisTemplate.class)
    @ConditionalOnProperty(name = "drizzlepal.cache.type", havingValue = "TWO_LEVEL")
    static class TwoLevelCacheConfiguration {

        /**
         * 缓存专用 Redis 模板（key=String，value=byte[]）。
         *
         * @param connectionFactory
         *        Redis 连接工厂（由使用方提供）
         * @return Redis 模板
         */
        @Bean(name = "cacheRedisTemplate")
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
         * 缓存失效广播监听容器。
         *
         * @param connectionFactory
         *        Redis 连接工厂
         * @return 监听容器
         */
        @Bean(name = "cacheMessageListenerContainer")
        @ConditionalOnBean(RedisConnectionFactory.class)
        @ConditionalOnMissingBean(name = "cacheMessageListenerContainer")
        public RedisMessageListenerContainer cacheMessageListenerContainer(RedisConnectionFactory connectionFactory) {
            RedisMessageListenerContainer container = new RedisMessageListenerContainer();
            container.setConnectionFactory(connectionFactory);
            return container;
        }

        /**
         * 二级缓存管理器（L1 按本地规格，L2 复用远程缓存管理器，Pub/Sub 失效广播）。
         *
         * @param properties
         *        缓存配置属性
         * @param cacheRedisTemplate
         *        缓存 Redis 模板
         * @param cacheMessageListenerContainer
         *        失效广播监听容器
         * @return 缓存管理器
         */
        @Bean
        @ConditionalOnBean(name = "cacheRedisTemplate", value = RedisMessageListenerContainer.class)
        @ConditionalOnMissingBean(CacheManager.class)
        public CacheManager twoLevelCacheManager(CacheProperties properties,
                RedisTemplate<String, byte[]> cacheRedisTemplate,
                RedisMessageListenerContainer cacheMessageListenerContainer) {
            CacheProperties normalized = properties.normalized();
            Spec defaultSpec = normalized.defaultSpec();
            LocalCacheConfig level1Default = new LocalCacheConfig("l1", capacity(defaultSpec),
                    normalized.l1ExpireAfterWrite(), defaultSpec.expireAfterAccess(), policy(defaultSpec));
            Map<String, LocalCacheConfig> level1Specs = new LinkedHashMap<>();
            normalized.specs().forEach((name, spec) -> level1Specs.put(name, new LocalCacheConfig(name,
                    capacity(spec), spec.expireAfterWrite(), spec.expireAfterAccess(), policy(spec))));
            RedisCacheManager level2Manager = new RedisCacheManager(cacheRedisTemplate,
                    redisDefaultConfig(normalized), redisSpecs(normalized));
            return new TwoLevelCacheManager(level2Manager, cacheRedisTemplate, cacheMessageListenerContainer,
                    level1Default, level1Specs, normalized.invalidationChannel());
        }

    }

    /** 本地缓存装配：type=LOCAL（默认/未配置）或 Redis 相关依赖缺失时的兜底。 */
    @Configuration(proxyBeanMethods = false)
    static class LocalCacheConfiguration {

        /**
         * 本地缓存管理器。
         *
         * @param properties
         *        缓存配置属性
         * @return 缓存管理器
         */
        @Bean
        @ConditionalOnMissingBean(CacheManager.class)
        public CacheManager localCacheManager(CacheProperties properties) {
            CacheProperties normalized = properties.normalized();
            Spec defaultSpec = normalized.defaultSpec();
            LocalCacheConfig defaultConfig = new LocalCacheConfig("default", capacity(defaultSpec),
                    defaultSpec.expireAfterWrite(), defaultSpec.expireAfterAccess(), policy(defaultSpec));
            Map<String, LocalCacheConfig> specs = new LinkedHashMap<>();
            normalized.specs().forEach((name, spec) -> specs.put(name, new LocalCacheConfig(name, capacity(spec),
                    spec.expireAfterWrite(), spec.expireAfterAccess(), policy(spec))));
            return new LocalCacheManager(defaultConfig, specs);
        }

    }

    static int capacity(Spec spec) {
        return spec.capacity() == null ? LocalCacheConfig.DEFAULT_CAPACITY : spec.capacity();
    }

    static EvictionPolicy policy(Spec spec) {
        return spec.evictionPolicy() == null ? LocalCacheConfig.DEFAULT_POLICY : spec.evictionPolicy();
    }

    static RedisCacheConfig redisDefaultConfig(CacheProperties properties) {
        return new RedisCacheConfig("default", RedisCacheConfig.DEFAULT_KEY_PREFIX,
                properties.defaultSpec().expireAfterWrite());
    }

    static Map<String, RedisCacheConfig> redisSpecs(CacheProperties properties) {
        Map<String, RedisCacheConfig> specs = new LinkedHashMap<>();
        properties.specs().forEach((name, spec) -> specs.put(name, new RedisCacheConfig(name,
                RedisCacheConfig.DEFAULT_KEY_PREFIX, spec.expireAfterWrite())));
        return specs;
    }

}
