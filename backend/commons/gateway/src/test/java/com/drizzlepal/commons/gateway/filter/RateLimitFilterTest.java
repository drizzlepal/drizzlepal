package com.drizzlepal.commons.gateway.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import com.drizzlepal.commons.gateway.config.GatewayProperties;
import com.drizzlepal.commons.gateway.config.GatewayProperties.KeyStrategy;
import com.drizzlepal.commons.gateway.config.GatewayProperties.RateLimit;
import com.drizzlepal.commons.gateway.service.RateLimitService;
import com.drizzlepal.commons.logging.LogContext;
import com.drizzlepal.commons.test.TestIo;
import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.ObjectMapper;

class RateLimitFilterTest {

    /**
     * ErrorResponse 以 code()/type() 等非 getter 风格访问器暴露字段， 默认 Jackson
     * 发现不到任何属性，这里在测试内按字段可见性构建映射器。
     */
    private static ObjectMapper testObjectMapper() {
        return new ObjectMapper().setVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY);
    }

    @AfterEach
    void clearLogContext() {
        LogContext.clear();
    }

    /** 记录被调用的限流 key，便于断言维度。 */
    private static final class RecordingRateLimitService extends RateLimitService {

        private final boolean allowed;
        private final List<String> keys = new ArrayList<>();

        private RecordingRateLimitService(boolean allowed) {
            super(null);
            this.allowed = allowed;
        }

        @Override
        public boolean tryAcquire(String key, long limit, long windowSeconds) {
            keys.add(key);
            return allowed;
        }

        @Override
        public String buildKey(String dimension) {
            return "gateway:rl:" + dimension;
        }

    }

    private RateLimit buildConfig() {
        GatewayProperties properties = new GatewayProperties();
        RateLimit config = properties.getRateLimit();
        config.setLimit(3);
        config.setWindowSeconds(60);
        return config;
    }

    @Test
    void rejectsWhenLimitExceeded() throws Exception {
        RecordingRateLimitService service = new RecordingRateLimitService(false);
        RateLimitFilterOrder04 filter = new RateLimitFilterOrder04(service, buildConfig(), testObjectMapper());
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/tags");
        request.setRemoteAddr("127.0.0.1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        boolean[] chainInvoked = { false };

        filter.doFilter(request, response, (req, res) -> chainInvoked[0] = true);

        TestIo.input("uri", "/api/tags");
        TestIo.output("status", response.getStatus());
        TestIo.output("chainInvoked", chainInvoked[0]);
        TestIo.output("contentType", response.getContentType());
        TestIo.output("body", response.getContentAsString());
        assertEquals(429, response.getStatus());
        assertFalse(chainInvoked[0]);
        assertTrue(response.getContentAsString().contains("RATE_LIMITED"));
        assertTrue(response.getContentAsString().contains("请求过于频繁"));
    }

    @Test
    void passesWhenAllowed() throws Exception {
        RecordingRateLimitService service = new RecordingRateLimitService(true);
        RateLimitFilterOrder04 filter = new RateLimitFilterOrder04(service, buildConfig(), testObjectMapper());
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/tags");
        request.setRemoteAddr("127.0.0.1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        boolean[] chainInvoked = { false };

        filter.doFilter(request, response, (req, res) -> chainInvoked[0] = true);

        TestIo.input("uri", "/api/tags");
        TestIo.output("status", response.getStatus());
        TestIo.output("chainInvoked", chainInvoked[0]);
        assertEquals(200, response.getStatus());
        assertTrue(chainInvoked[0]);
    }

    @Test
    void skipsRateLimitForExcludedPath() throws Exception {
        RateLimit config = buildConfig();
        config.setExcludePaths(new String[]{ "/swagger-ui" });
        RecordingRateLimitService service = new RecordingRateLimitService(false);
        RateLimitFilterOrder04 filter = new RateLimitFilterOrder04(service, config, testObjectMapper());
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/swagger-ui/index.html");
        request.setRemoteAddr("127.0.0.1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        boolean[] chainInvoked = { false };
        // 过滤器按 LogContext.httpPath 判断排除路径，单元测试中直接预置上下文
        LogContext.setHttpPath("/swagger-ui/index.html");

        filter.doFilter(request, response, (req, res) -> chainInvoked[0] = true);

        TestIo.input("uri", "/swagger-ui/index.html");
        TestIo.output("chainInvoked", chainInvoked[0]);
        TestIo.output("rateLimitKeyCount", service.keys.size());
        assertTrue(chainInvoked[0]);
        assertTrue(service.keys.isEmpty());
    }

    @Test
    void buildsIpAndPathKeyForIpPathStrategy() throws Exception {
        RateLimit config = buildConfig();
        config.setKeyStrategy(KeyStrategy.IP_PATH);
        RecordingRateLimitService service = new RecordingRateLimitService(true);
        RateLimitFilterOrder04 filter = new RateLimitFilterOrder04(service, config, testObjectMapper());
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/tags");
        request.setRemoteAddr("10.1.1.1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> {});

        TestIo.input("ip", "10.1.1.1");
        TestIo.output("rateLimitKey", service.keys.isEmpty() ? "" : service.keys.get(0));
        assertEquals(1, service.keys.size());
        assertTrue(service.keys.get(0).contains("10.1.1.1"));
        assertTrue(service.keys.get(0).contains("/api/tags"));
    }

    @Test
    void buildsIpOnlyKeyForIpStrategy() throws Exception {
        RateLimit config = buildConfig();
        config.setKeyStrategy(KeyStrategy.IP);
        RecordingRateLimitService service = new RecordingRateLimitService(true);
        RateLimitFilterOrder04 filter = new RateLimitFilterOrder04(service, config, testObjectMapper());
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/tags");
        request.setRemoteAddr("10.1.1.1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> {});

        TestIo.input("ip", "10.1.1.1");
        TestIo.output("rateLimitKey", service.keys.isEmpty() ? "" : service.keys.get(0));
        assertEquals(1, service.keys.size());
        assertTrue(service.keys.get(0).contains("10.1.1.1"));
        assertFalse(service.keys.get(0).contains("/api/tags"));
    }

}
