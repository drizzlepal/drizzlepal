package com.drizzlepal.commons.cache;


import org.testcontainers.containers.GenericContainer;
import org.testcontainers.utility.DockerImageName;

import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/**
 * Redis 缓存集成测试基类：静态单例容器（JVM 级），所有测试类共享，
 * 避免动态端口与上下文缓存冲突（对齐项目 Testcontainers 容器生命周期规范）。
 */
public abstract class AbstractRedisCacheIntegrationTest {

    protected static final GenericContainer<?> REDIS = new GenericContainer<>(DockerImageName.parse("redis:7.2"))
            .withExposedPorts(6379);

    protected static LettuceConnectionFactory connectionFactory;

    protected static RedisTemplate<String, byte[]> cacheRedisTemplate;

    protected static RedisMessageListenerContainer listenerContainer;

    static {
        REDIS.start();
        connectionFactory = new LettuceConnectionFactory(
                new RedisStandaloneConfiguration(REDIS.getHost(), REDIS.getMappedPort(6379)));
        connectionFactory.afterPropertiesSet();

        cacheRedisTemplate = new RedisTemplate<>();
        cacheRedisTemplate.setConnectionFactory(connectionFactory);
        cacheRedisTemplate.setKeySerializer(new StringRedisSerializer());
        cacheRedisTemplate.setHashKeySerializer(new StringRedisSerializer());
        cacheRedisTemplate.setValueSerializer(RedisSerializer.byteArray());
        cacheRedisTemplate.setHashValueSerializer(RedisSerializer.byteArray());
        cacheRedisTemplate.afterPropertiesSet();

        listenerContainer = new RedisMessageListenerContainer();
        listenerContainer.setConnectionFactory(connectionFactory);
        listenerContainer.afterPropertiesSet();
        listenerContainer.start();

        // JVM 退出时统一回收；测试类间共享静态实例，不能用 @AfterAll（会破坏后续复用类）
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            listenerContainer.stop();
            connectionFactory.destroy();
            REDIS.stop();
        }));
    }

}
