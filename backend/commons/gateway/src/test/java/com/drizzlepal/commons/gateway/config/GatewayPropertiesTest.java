package com.drizzlepal.commons.gateway.config;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/**
 * {@link GatewayProperties} 单元测试：验证访问日志采样相关配置项的读写与默认值。
 */
class GatewayPropertiesTest {

    @Test
    void shouldExposeAccessLogSamplingDefaults() {
        GatewayProperties properties = new GatewayProperties();
        TestIo.input("defaultReadOnlyInterval", properties.getAccessLogReadOnlyIntervalMs());
        TestIo.output("excludePathCount", properties.getAccessLogExcludePaths().length);
        assertEquals(5000L, properties.getAccessLogReadOnlyIntervalMs());
        assertTrue(properties.getAccessLogExcludePaths().length > 0);
        assertTrue(properties.getAccessLogRateLimit().isEmpty());
    }

    @Test
    void shouldSetAccessLogSamplingOptions() {
        GatewayProperties properties = new GatewayProperties();
        properties.setAccessLogReadOnlyIntervalMs(1000L);
        properties.setAccessLogExcludePaths(new String[] {"/actuator"});
        properties.setAccessLogRateLimit(Map.of("/api", 10L));

        TestIo.input("readOnlyInterval", 1000L);
        TestIo.output("interval", properties.getAccessLogReadOnlyIntervalMs());
        assertEquals(1000L, properties.getAccessLogReadOnlyIntervalMs());
        assertArrayEquals(new String[] {"/actuator"}, properties.getAccessLogExcludePaths());
        assertEquals(10L, properties.getAccessLogRateLimit().get("/api"));
    }

    @Test
    void nullExcludePaths_shouldFallBackToEmpty() {
        GatewayProperties properties = new GatewayProperties();
        properties.setAccessLogExcludePaths(null);
        TestIo.input("excludePaths", "null");
        TestIo.output("length", properties.getAccessLogExcludePaths().length);
        assertTrue(properties.getAccessLogExcludePaths().length == 0);
    }

    @Test
    void nullRateLimit_shouldFallBackToEmpty() {
        GatewayProperties properties = new GatewayProperties();
        properties.setAccessLogRateLimit(null);
        TestIo.input("rateLimit", "null");
        TestIo.output("empty", properties.getAccessLogRateLimit().isEmpty());
        assertTrue(properties.getAccessLogRateLimit().isEmpty());
    }
}