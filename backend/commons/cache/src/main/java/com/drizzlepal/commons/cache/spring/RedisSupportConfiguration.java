package com.drizzlepal.commons.cache.spring;

import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import com.drizzlepal.commons.cache.redis.RedisCacheManager;
import com.drizzlepal.commons.cache.twolevel.TwoLevelCacheManager;

/**
 * Redis 支撑装配：提供缓存专用 RedisTemplate / 失效广播监听容器与 Redis 系工厂。
 * <p>类级 {@code @ConditionalOnClass} 保证 classpath 无 spring-data-redis（可选依赖未传递）
 * 时整体跳过，不影响 LOCAL 缓存。</p>
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnClass(RedisTemplate.class)
public class RedisSupportConfiguration {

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
     * 纯 Redis 缓存工厂（type=REDIS）。
     *
     * @param cacheRedisTemplate
     *        缓存 Redis 模板
     * @return 纯 Redis 缓存工厂；Redis 模板不可用时工厂 create 返回 null
     */
    @Bean
    @ConditionalOnBean(name = "cacheRedisTemplate")
    public CacheManagerFactory redisCacheManagerFactory(RedisTemplate<String, byte[]> cacheRedisTemplate) {
        return new CacheManagerFactory() {

            @Override
            public boolean supports(String type) {
                return "REDIS".equalsIgnoreCase(type);
            }

            @Override
            public int getOrder() {
                return 0;
            }

            @Override
            public com.drizzlepal.commons.cache.api.CacheManager create(CacheProperties properties) {
                CacheProperties normalized = properties.normalized();
                return new RedisCacheManager(cacheRedisTemplate,
                        CacheAutoConfiguration.redisDefaultConfig(normalized),
                        CacheAutoConfiguration.redisSpecs(normalized));
            }

        };
    }

    /**
     * 二级缓存工厂（type=TWO_LEVEL）：L1=本地短 TTL，L2=Redis + 失效广播。
     *
     * @param cacheRedisTemplate
     *        缓存 Redis 模板
     * @param cacheMessageListenerContainer
     *        失效广播监听容器
     * @return 二级缓存工厂；Redis 模板或监听容器不可用时工厂 create 返回 null
     */
    @Bean
    @ConditionalOnBean(name = "cacheRedisTemplate", value = RedisMessageListenerContainer.class)
    public CacheManagerFactory twoLevelCacheManagerFactory(RedisTemplate<String, byte[]> cacheRedisTemplate,
            RedisMessageListenerContainer cacheMessageListenerContainer) {
        return new CacheManagerFactory() {

            @Override
            public boolean supports(String type) {
                return "TWO_LEVEL".equalsIgnoreCase(type);
            }

            @Override
            public int getOrder() {
                return 0;
            }

            @Override
            public com.drizzlepal.commons.cache.api.CacheManager create(CacheProperties properties) {
                CacheProperties normalized = properties.normalized();
                CacheProperties.Spec defaultSpec = normalized.defaultSpec();
                com.drizzlepal.commons.cache.local.LocalCacheConfig level1Default =
                        new com.drizzlepal.commons.cache.local.LocalCacheConfig("l1",
                                CacheAutoConfiguration.capacity(defaultSpec), normalized.l1ExpireAfterWrite(),
                                defaultSpec.expireAfterAccess(), CacheAutoConfiguration.policy(defaultSpec));
                java.util.Map<String, com.drizzlepal.commons.cache.local.LocalCacheConfig> level1Specs =
                        new java.util.LinkedHashMap<>();
                normalized.specs().forEach((name, spec) -> level1Specs.put(name,
                        new com.drizzlepal.commons.cache.local.LocalCacheConfig(name,
                                CacheAutoConfiguration.capacity(spec), spec.expireAfterWrite(),
                                spec.expireAfterAccess(), CacheAutoConfiguration.policy(spec))));
                RedisCacheManager level2Manager = new RedisCacheManager(cacheRedisTemplate,
                        CacheAutoConfiguration.redisDefaultConfig(normalized),
                        CacheAutoConfiguration.redisSpecs(normalized));
                return new TwoLevelCacheManager(level2Manager, cacheRedisTemplate, cacheMessageListenerContainer,
                        level1Default, level1Specs, normalized.invalidationChannel());
            }

        };
    }

}
