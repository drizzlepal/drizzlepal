package com.drizzlepal.commons.gateway.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import com.drizzlepal.commons.gateway.config.GatewayProperties;
import com.drizzlepal.commons.gateway.config.GatewayProperties.KeyStrategy;
import com.drizzlepal.commons.gateway.config.GatewayProperties.RateLimit;
import com.drizzlepal.commons.gateway.service.RateLimitService;
import com.drizzlepal.commons.test.TestIo;
import com.fasterxml.jackson.databind.ObjectMapper;

class RateLimitFilterTest {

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
        RateLimitFilterOrder04 filter = new RateLimitFilterOrder04(service, buildConfig(), new ObjectMapper());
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
        RateLimitFilterOrder04 filter = new RateLimitFilterOrder04(service, buildConfig(), new ObjectMapper());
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
        config.setExcludePaths(new String[] { "/swagger-ui" });
        RecordingRateLimitService service = new RecordingRateLimitService(false);
        RateLimitFilterOrder04 filter = new RateLimitFilterOrder04(service, config, new ObjectMapper());
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/swagger-ui/index.html");
        request.setRemoteAddr("127.0.0.1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        boolean[] chainInvoked = { false };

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
        RateLimitFilterOrder04 filter = new RateLimitFilterOrder04(service, config, new ObjectMapper());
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
        RateLimitFilterOrder04 filter = new RateLimitFilterOrder04(service, config, new ObjectMapper());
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
