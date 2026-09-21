package com.drizzlepal.commons.gateway.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.drizzlepal.commons.test.TestIo;

/**
 * 网关 Redis 能力集成测试（限流 + 流量统计），依赖一个 Redis 容器。 与其它集成测试串行运行（容器端口冲突）。
 */
@Testcontainers(disabledWithoutDocker = true)
class GatewayRedisIntegrationTest {

    private static final DateTimeFormatter MINUTE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmm");

    @Container
    static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

    private RateLimitService rateLimitService;
    private TrafficStatisticsService statisticsService;

    @BeforeEach
    void setUp() {
        RedisStandaloneConfiguration standaloneConfiguration = new RedisStandaloneConfiguration(redis.getHost(),
                redis.getMappedPort(6379));
        LettuceConnectionFactory factory = new LettuceConnectionFactory(standaloneConfiguration);
        factory.afterPropertiesSet();
        StringRedisTemplate template = new StringRedisTemplate(factory);
        template.afterPropertiesSet();
        rateLimitService = new RateLimitService(template);
        statisticsService = new TrafficStatisticsService(template);
        template.delete(RateLimitService.KEY_PREFIX + "*");
        template.delete(TrafficStatisticsService.KEY_PREFIX + "*");
    }

    @Test
    void allowsUpToLimitWithinWindow() {
        String key = rateLimitService.buildKey("ip:127.0.0.1");
        boolean first = rateLimitService.tryAcquire(key, 3, 60);
        boolean second = rateLimitService.tryAcquire(key, 3, 60);
        boolean third = rateLimitService.tryAcquire(key, 3, 60);
        boolean fourth = rateLimitService.tryAcquire(key, 3, 60);

        TestIo.input("limit", 3);
        TestIo.output("first", first);
        TestIo.output("second", second);
        TestIo.output("third", third);
        TestIo.output("fourth", fourth);
        assertTrue(first);
        assertTrue(second);
        assertTrue(third);
        assertFalse(fourth);
    }

    @Test
    void releasesQuotaAfterWindowSlides() throws InterruptedException {
        String key = rateLimitService.buildKey("ip:10.0.0.1");
        boolean first = rateLimitService.tryAcquire(key, 1, 1);
        boolean second = rateLimitService.tryAcquire(key, 1, 1);
        Thread.sleep(1100);
        boolean third = rateLimitService.tryAcquire(key, 1, 1);

        TestIo.input("windowSeconds", 1);
        TestIo.output("first", first);
        TestIo.output("second", second);
        TestIo.output("thirdAfterWait", third);
        assertTrue(first);
        assertFalse(second);
        assertTrue(third);
    }

    @Test
    void usesIndependentKeys() {
        String keyA = rateLimitService.buildKey("ip:10.0.0.2");
        String keyB = rateLimitService.buildKey("ip:10.0.0.3");
        boolean a = rateLimitService.tryAcquire(keyA, 1, 60);
        boolean b = rateLimitService.tryAcquire(keyB, 1, 60);
        boolean a2 = rateLimitService.tryAcquire(keyA, 1, 60);

        TestIo.input("keyA", keyA);
        TestIo.output("firstA", a);
        TestIo.output("firstB", b);
        TestIo.output("secondA", a2);
        assertTrue(a);
        assertTrue(b);
        assertFalse(a2);
    }

    @Test
    void recordsAndReadsTrafficCounts() {
        statisticsService.record("GET", "/api/tags", 200);
        statisticsService.record("GET", "/api/tags", 200);
        statisticsService.record("POST", "/api/tags", 201);

        String minute = LocalDateTime.now().format(MINUTE_FORMAT);
        long getCount = statisticsService.countInMinute(minute, "GET /api/tags 200");
        long postCount = statisticsService.countInMinute(minute, "POST /api/tags 201");

        TestIo.input("minute", minute);
        TestIo.output("getCount", getCount);
        TestIo.output("postCount", postCount);
        assertEquals(2, getCount);
        assertEquals(1, postCount);
    }

    @Test
    void returnsZeroForUnseenCount() {
        String minute = LocalDateTime.now().format(MINUTE_FORMAT);

        long count = statisticsService.countInMinute(minute, "DELETE /api/none 204");

        TestIo.input("field", "DELETE /api/none 204");
        TestIo.output("count", count);
        assertEquals(0, count);
    }

}
