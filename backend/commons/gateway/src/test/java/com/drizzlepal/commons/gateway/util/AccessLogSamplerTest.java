package com.drizzlepal.commons.gateway.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.gateway.config.GatewayProperties;
import com.drizzlepal.commons.gateway.config.GatewayProperties.AccessLogRateLimitKeyStrategy;
import com.drizzlepal.commons.test.TestIo;

/**
 * {@link AccessLogSampler} 单元测试：验证只读采样、错误请求放行、排除路径、显式前缀限流、各限流维度与过期清理。
 */
class AccessLogSamplerTest {

    @Test
    void readOnlyRequest_shouldSampleWithinInterval() {
        GatewayProperties properties = new GatewayProperties();
        properties.setAccessLogReadOnlyIntervalMs(60_000L);
        AccessLogSampler sampler = new AccessLogSampler(properties);

        boolean first = sampler.shouldSkip("/api/contents", "GET", 200, "127.0.0.1", "device-1");
        boolean second = sampler.shouldSkip("/api/contents", "GET", 200, "127.0.0.1", "device-1");
        TestIo.input("method", "GET");
        TestIo.output("firstSkip", first);
        TestIo.output("secondSkip", second);
        assertFalse(first);
        assertTrue(second);
    }

    @Test
    void errorResponse_shouldNeverBeSkipped() {
        GatewayProperties properties = new GatewayProperties();
        properties.setAccessLogReadOnlyIntervalMs(60_000L);
        AccessLogSampler sampler = new AccessLogSampler(properties);

        sampler.shouldSkip("/api/contents", "GET", 200, "127.0.0.1", "device-1");
        boolean skipped = sampler.shouldSkip("/api/contents", "GET", 500, "127.0.0.1", "device-1");
        TestIo.input("status", 500);
        TestIo.output("skipped", skipped);
        assertFalse(skipped);
    }

    @Test
    void excludedPath_shouldBeSkipped() {
        GatewayProperties properties = new GatewayProperties();
        AccessLogSampler sampler = new AccessLogSampler(properties);

        boolean skipped = sampler.shouldSkip("/v3/api-docs/swagger-config", "GET", 200, "127.0.0.1", "device-1");
        TestIo.input("path", "/v3/api-docs/swagger-config");
        TestIo.output("skipped", skipped);
        assertTrue(skipped);
    }

    @Test
    void configuredPrefix_shouldApplyToAllMethods() {
        GatewayProperties properties = new GatewayProperties();
        properties.setAccessLogRateLimit(Map.of("/api/message/messages/unread-count", 60_000L));
        AccessLogSampler sampler = new AccessLogSampler(properties);

        boolean first = sampler.shouldSkip("/api/message/messages/unread-count", "POST", 200, "127.0.0.1", "d");
        boolean second = sampler.shouldSkip("/api/message/messages/unread-count", "POST", 200, "127.0.0.1", "d");
        TestIo.input("method", "POST");
        TestIo.output("firstSkip", first);
        TestIo.output("secondSkip", second);
        assertFalse(first);
        assertTrue(second);
    }

    @Test
    void readOnlyIntervalDisabled_shouldNotSkip() {
        GatewayProperties properties = new GatewayProperties();
        properties.setAccessLogReadOnlyIntervalMs(0L);
        AccessLogSampler sampler = new AccessLogSampler(properties);

        boolean first = sampler.shouldSkip("/api/contents", "GET", 200, "127.0.0.1", "device-1");
        boolean second = sampler.shouldSkip("/api/contents", "GET", 200, "127.0.0.1", "device-1");
        TestIo.input("intervalMs", 0);
        TestIo.output("firstSkip", first);
        TestIo.output("secondSkip", second);
        assertFalse(first);
        assertFalse(second);
    }

    @Test
    void writeMethod_shouldNotBeSampledByReadOnlyInterval() {
        GatewayProperties properties = new GatewayProperties();
        properties.setAccessLogReadOnlyIntervalMs(60_000L);
        AccessLogSampler sampler = new AccessLogSampler(properties);

        boolean first = sampler.shouldSkip("/api/contents", "POST", 200, "127.0.0.1", "d");
        boolean second = sampler.shouldSkip("/api/contents", "POST", 200, "127.0.0.1", "d");
        TestIo.input("method", "POST");
        TestIo.output("firstSkip", first);
        TestIo.output("secondSkip", second);
        assertFalse(first);
        assertFalse(second);
    }

    @Test
    void headAndOptions_shouldBeTreatedAsReadOnly() {
        GatewayProperties properties = new GatewayProperties();
        properties.setAccessLogReadOnlyIntervalMs(60_000L);
        AccessLogSampler sampler = new AccessLogSampler(properties);

        boolean headFirst = sampler.shouldSkip("/api/x", "HEAD", 200, "127.0.0.1", "d");
        boolean headSecond = sampler.shouldSkip("/api/x", "HEAD", 200, "127.0.0.1", "d");
        boolean optionsFirst = sampler.shouldSkip("/api/y", "OPTIONS", 200, "127.0.0.1", "d");
        boolean optionsSecond = sampler.shouldSkip("/api/y", "OPTIONS", 200, "127.0.0.1", "d");
        TestIo.input("method", "HEAD/OPTIONS");
        TestIo.output("headSecond", headSecond);
        TestIo.output("optionsSecond", optionsSecond);
        assertFalse(headFirst);
        assertTrue(headSecond);
        assertFalse(optionsFirst);
        assertTrue(optionsSecond);
    }

    @Test
    void pathStrategy_shouldShareKeyAcrossIps() {
        GatewayProperties properties = new GatewayProperties();
        properties.setAccessLogReadOnlyIntervalMs(60_000L);
        properties.setAccessLogRateLimitKeyStrategy(AccessLogRateLimitKeyStrategy.PATH);
        AccessLogSampler sampler = new AccessLogSampler(properties);

        boolean first = sampler.shouldSkip("/api/contents", "GET", 200, "1.1.1.1", "d1");
        boolean second = sampler.shouldSkip("/api/contents", "GET", 200, "2.2.2.2", "d2");
        TestIo.input("strategy", "PATH");
        TestIo.output("secondSkip", second);
        assertFalse(first);
        assertTrue(second);
    }

    @Test
    void ipStrategy_shouldKeyByClientIp() {
        GatewayProperties properties = new GatewayProperties();
        properties.setAccessLogRateLimit(Map.of("/api", 60_000L));
        properties.setAccessLogRateLimitKeyStrategy(AccessLogRateLimitKeyStrategy.IP);
        AccessLogSampler sampler = new AccessLogSampler(properties);

        boolean first = sampler.shouldSkip("/api/a", "GET", 200, "1.1.1.1", "d1");
        boolean sameIp = sampler.shouldSkip("/api/b", "GET", 200, "1.1.1.1", "d2");
        boolean otherIp = sampler.shouldSkip("/api/a", "GET", 200, "2.2.2.2", "d1");
        TestIo.input("strategy", "IP");
        TestIo.output("sameIpSkip", sameIp);
        TestIo.output("otherIpSkip", otherIp);
        assertFalse(first);
        assertTrue(sameIp);
        assertFalse(otherIp);
    }

    @Test
    void ipPathStrategy_shouldKeyByIpAndPath() {
        GatewayProperties properties = new GatewayProperties();
        properties.setAccessLogReadOnlyIntervalMs(60_000L);
        properties.setAccessLogRateLimitKeyStrategy(AccessLogRateLimitKeyStrategy.IP_PATH);
        AccessLogSampler sampler = new AccessLogSampler(properties);

        boolean first = sampler.shouldSkip("/api/a", "GET", 200, "1.1.1.1", "d1");
        boolean sameKey = sampler.shouldSkip("/api/a", "GET", 200, "1.1.1.1", "d9");
        boolean diffPath = sampler.shouldSkip("/api/b", "GET", 200, "1.1.1.1", "d1");
        TestIo.input("strategy", "IP_PATH");
        TestIo.output("sameKeySkip", sameKey);
        TestIo.output("diffPathSkip", diffPath);
        assertFalse(first);
        assertTrue(sameKey);
        assertFalse(diffPath);
    }

    @Test
    void deviceStrategy_shouldKeyByDeviceId() {
        GatewayProperties properties = new GatewayProperties();
        properties.setAccessLogRateLimit(Map.of("/api", 60_000L));
        properties.setAccessLogRateLimitKeyStrategy(AccessLogRateLimitKeyStrategy.DEVICE_ID);
        AccessLogSampler sampler = new AccessLogSampler(properties);

        boolean first = sampler.shouldSkip("/api/a", "GET", 200, "1.1.1.1", "device-1");
        boolean sameDevice = sampler.shouldSkip("/api/b", "GET", 200, "9.9.9.9", "device-1");
        boolean otherDevice = sampler.shouldSkip("/api/a", "GET", 200, "1.1.1.1", "device-2");
        TestIo.input("strategy", "DEVICE_ID");
        TestIo.output("sameDeviceSkip", sameDevice);
        TestIo.output("otherDeviceSkip", otherDevice);
        assertFalse(first);
        assertTrue(sameDevice);
        assertFalse(otherDevice);
    }

    @Test
    void devicePathStrategy_shouldKeyByDeviceAndPath() {
        GatewayProperties properties = new GatewayProperties();
        properties.setAccessLogReadOnlyIntervalMs(60_000L);
        properties.setAccessLogRateLimitKeyStrategy(AccessLogRateLimitKeyStrategy.DEVICE_PATH);
        AccessLogSampler sampler = new AccessLogSampler(properties);

        boolean first = sampler.shouldSkip("/api/a", "GET", 200, "1.1.1.1", "device-1");
        boolean sameKey = sampler.shouldSkip("/api/a", "GET", 200, "9.9.9.9", "device-1");
        boolean diffPath = sampler.shouldSkip("/api/b", "GET", 200, "1.1.1.1", "device-1");
        TestIo.input("strategy", "DEVICE_PATH");
        TestIo.output("sameKeySkip", sameKey);
        TestIo.output("diffPathSkip", diffPath);
        assertFalse(first);
        assertTrue(sameKey);
        assertFalse(diffPath);
    }

    @Test
    void nullStrategy_shouldFallbackToPath() {
        GatewayProperties properties = new GatewayProperties();
        properties.setAccessLogReadOnlyIntervalMs(60_000L);
        properties.setAccessLogRateLimitKeyStrategy(null);
        AccessLogSampler sampler = new AccessLogSampler(properties);

        boolean first = sampler.shouldSkip("/api/a", "GET", 200, "1.1.1.1", "d1");
        boolean second = sampler.shouldSkip("/api/a", "GET", 200, "2.2.2.2", "d2");
        TestIo.input("strategy", "null");
        TestIo.output("secondSkip", second);
        assertFalse(first);
        assertTrue(second);
    }

    @Test
    void longestPrefix_shouldWin() {
        GatewayProperties properties = new GatewayProperties();
        properties.setAccessLogRateLimit(Map.of("/api", 1L, "/api/admin/logs", 60_000L));
        AccessLogSampler sampler = new AccessLogSampler(properties);

        boolean first = sampler.shouldSkip("/api/admin/logs", "GET", 200, "1.1.1.1", "d");
        boolean second = sampler.shouldSkip("/api/admin/logs", "GET", 200, "1.1.1.1", "d");
        TestIo.input("path", "/api/admin/logs");
        TestIo.output("secondSkip", second);
        assertFalse(first);
        assertTrue(second);
    }

    @Test
    void blankExcludeEntries_shouldBeIgnored() {
        GatewayProperties properties = new GatewayProperties();
        properties.setAccessLogExcludePaths(new String[] {null, "  ", "/actuator"});
        AccessLogSampler sampler = new AccessLogSampler(properties);

        boolean excluded = sampler.shouldSkip("/actuator/health", "GET", 200, "1.1.1.1", "d");
        boolean notExcluded = sampler.shouldSkip("/api/contents", "GET", 200, "1.1.1.1", "d");
        TestIo.input("path", "/actuator/health");
        TestIo.output("excluded", excluded);
        TestIo.output("notExcluded", notExcluded);
        assertTrue(excluded);
        assertFalse(notExcluded);
    }

    @Test
    void nullPath_shouldBeHandled() {
        GatewayProperties properties = new GatewayProperties();
        properties.setAccessLogReadOnlyIntervalMs(60_000L);
        AccessLogSampler sampler = new AccessLogSampler(properties);

        boolean first = sampler.shouldSkip(null, "GET", 200, "1.1.1.1", "d");
        boolean second = sampler.shouldSkip(null, "GET", 200, "1.1.1.1", "d");
        TestIo.input("path", "null");
        TestIo.output("firstSkip", first);
        TestIo.output("secondSkip", second);
        assertFalse(first);
        assertTrue(second);
    }

    @Test
    void mapWithNullPrefix_shouldIgnoreNullKey() {
        GatewayProperties properties = new GatewayProperties();
        java.util.Map<String, Long> rateLimit = new java.util.HashMap<>();
        rateLimit.put(null, 60_000L);
        rateLimit.put("/api/contents", 60_000L);
        properties.setAccessLogRateLimit(rateLimit);
        properties.setAccessLogReadOnlyIntervalMs(60_000L);
        AccessLogSampler sampler = new AccessLogSampler(properties);

        boolean first = sampler.shouldSkip("/api/contents", "GET", 200, "1.1.1.1", "d");
        boolean second = sampler.shouldSkip("/api/contents", "GET", 200, "1.1.1.1", "d");
        TestIo.input("rateLimitKeys", rateLimit.keySet());
        TestIo.output("secondSkip", second);
        assertFalse(first);
        assertTrue(second);
    }

    @Test
    void negativeReadOnlyInterval_shouldNotSkip() {
        GatewayProperties properties = new GatewayProperties();
        properties.setAccessLogReadOnlyIntervalMs(-1L);
        AccessLogSampler sampler = new AccessLogSampler(properties);

        boolean first = sampler.shouldSkip("/api/contents", "GET", 200, "127.0.0.1", "device-1");
        boolean second = sampler.shouldSkip("/api/contents", "GET", 200, "127.0.0.1", "device-1");
        TestIo.input("intervalMs", -1);
        TestIo.output("firstSkip", first);
        TestIo.output("secondSkip", second);
        assertFalse(first);
        assertFalse(second);
    }

    @Test
    void tooManyKeys_shouldPruneWithoutError() {
        GatewayProperties properties = new GatewayProperties();
        properties.setAccessLogReadOnlyIntervalMs(60_000L);
        AccessLogSampler sampler = new AccessLogSampler(properties);

        boolean last = false;
        for (int i = 0; i < 5000; i++) {
            last = sampler.shouldSkip("/api/item/" + i, "GET", 200, "1.1.1.1", "d");
        }
        TestIo.input("iterations", 5000);
        TestIo.output("lastSkip", last);
        assertFalse(last);
    }
}