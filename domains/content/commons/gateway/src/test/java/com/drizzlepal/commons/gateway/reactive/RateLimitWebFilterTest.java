package com.drizzlepal.commons.gateway.reactive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;

import com.drizzlepal.commons.gateway.config.GatewayProperties;
import com.drizzlepal.commons.gateway.config.GatewayProperties.KeyStrategy;
import com.drizzlepal.commons.gateway.config.GatewayProperties.RateLimit;
import com.drizzlepal.commons.gateway.context.GatewayRequestContext;
import com.drizzlepal.commons.gateway.service.ReactiveRateLimitService;
import com.drizzlepal.commons.test.TestIo;
import com.fasterxml.jackson.databind.ObjectMapper;

import reactor.core.publisher.Mono;

class RateLimitWebFilterTest {

    /** 记录被调用的限流 key，便于断言维度。 */
    private static final class RecordingReactiveRateLimitService extends ReactiveRateLimitService {

        private final boolean allowed;
        private final List<String> keys = new ArrayList<>();

        private RecordingReactiveRateLimitService(boolean allowed) {
            super(null);
            this.allowed = allowed;
        }

        @Override
        public Mono<Boolean> tryAcquire(String key, long limit, long windowSeconds) {
            keys.add(key);
            return Mono.just(allowed);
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

    private MockServerWebExchange buildExchange(String method, String path, String remoteAddr) {
        MockServerHttpRequest request = MockServerHttpRequest
                .method(org.springframework.http.HttpMethod.valueOf(method), path)
                .remoteAddress(new java.net.InetSocketAddress(remoteAddr, 8080)).build();
        return MockServerWebExchange.from(request);
    }

    @Test
    void rejectsWhenLimitExceeded() throws Exception {
        RecordingReactiveRateLimitService service = new RecordingReactiveRateLimitService(false);
        RateLimitWebFilter filter = new RateLimitWebFilter(service, buildConfig(), new ObjectMapper());
        MockServerWebExchange exchange = buildExchange("GET", "/api/tags", "127.0.0.1");
        boolean[] chainInvoked = { false };

        filter.filter(exchange, chain -> {
            chainInvoked[0] = true;
            return Mono.empty();
        }).block();

        TestIo.input("uri", "/api/tags");
        TestIo.output("status", exchange.getResponse().getStatusCode().value());
        TestIo.output("chainInvoked", chainInvoked[0]);
        TestIo.output("contentType",
                exchange.getResponse().getHeaders().getContentType() != null
                        ? exchange.getResponse().getHeaders().getContentType().toString()
                        : "");
        TestIo.output("body", exchange.getResponse().toString());
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, exchange.getResponse().getStatusCode());
        assertFalse(chainInvoked[0]);
    }

    @Test
    void passesWhenAllowed() throws Exception {
        RecordingReactiveRateLimitService service = new RecordingReactiveRateLimitService(true);
        RateLimitWebFilter filter = new RateLimitWebFilter(service, buildConfig(), new ObjectMapper());
        MockServerWebExchange exchange = buildExchange("GET", "/api/tags", "127.0.0.1");
        boolean[] chainInvoked = { false };

        filter.filter(exchange, chain -> {
            chainInvoked[0] = true;
            return Mono.empty();
        }).block();

        TestIo.input("uri", "/api/tags");
        TestIo.output("chainInvoked", chainInvoked[0]);
        assertTrue(chainInvoked[0]);
    }

    @Test
    void skipsRateLimitForExcludedPath() {
        RateLimit config = buildConfig();
        config.setExcludePaths(new String[]{ "/swagger-ui" });
        RecordingReactiveRateLimitService service = new RecordingReactiveRateLimitService(false);
        RateLimitWebFilter filter = new RateLimitWebFilter(service, config, new ObjectMapper());
        MockServerWebExchange exchange = buildExchange("GET", "/swagger-ui/index.html", "127.0.0.1");
        boolean[] chainInvoked = { false };

        filter.filter(exchange, chain -> {
            chainInvoked[0] = true;
            return Mono.empty();
        }).block();

        TestIo.input("uri", "/swagger-ui/index.html");
        TestIo.output("chainInvoked", chainInvoked[0]);
        TestIo.output("rateLimitKeyCount", service.keys.size());
        assertTrue(chainInvoked[0]);
        assertTrue(service.keys.isEmpty());
    }

    @Test
    void buildsIpAndPathKeyForIpPathStrategy() {
        RateLimit config = buildConfig();
        config.setKeyStrategy(KeyStrategy.IP_PATH);
        RecordingReactiveRateLimitService service = new RecordingReactiveRateLimitService(true);
        RateLimitWebFilter filter = new RateLimitWebFilter(service, config, new ObjectMapper());
        MockServerWebExchange exchange = buildExchange("GET", "/api/tags", "10.1.1.1");

        filter.filter(exchange, chain -> Mono.empty()).block();

        TestIo.input("ip", "10.1.1.1");
        TestIo.output("rateLimitKey", service.keys.isEmpty() ? "" : service.keys.get(0));
        assertEquals(1, service.keys.size());
        assertTrue(service.keys.get(0).contains("10.1.1.1"));
        assertTrue(service.keys.get(0).contains("/api/tags"));
    }

    @Test
    void buildsIpOnlyKeyForIpStrategy() {
        RateLimit config = buildConfig();
        config.setKeyStrategy(KeyStrategy.IP);
        RecordingReactiveRateLimitService service = new RecordingReactiveRateLimitService(true);
        RateLimitWebFilter filter = new RateLimitWebFilter(service, config, new ObjectMapper());
        MockServerWebExchange exchange = buildExchange("GET", "/api/tags", "10.1.1.1");

        filter.filter(exchange, chain -> Mono.empty()).block();

        TestIo.input("ip", "10.1.1.1");
        TestIo.output("rateLimitKey", service.keys.isEmpty() ? "" : service.keys.get(0));
        assertEquals(1, service.keys.size());
        assertTrue(service.keys.get(0).contains("10.1.1.1"));
        assertFalse(service.keys.get(0).contains("/api/tags"));
    }

    @Test
    void usesContextIpWhenAvailable() {
        RateLimit config = buildConfig();
        config.setKeyStrategy(KeyStrategy.IP_PATH);
        RecordingReactiveRateLimitService service = new RecordingReactiveRateLimitService(true);
        RateLimitWebFilter filter = new RateLimitWebFilter(service, config, new ObjectMapper());
        MockServerWebExchange exchange = buildExchange("GET", "/api/tags", "127.0.0.1");
        GatewayRequestContext ctx = new GatewayRequestContext("GET", "/api/tags", "10.0.0.9", "tid-ctx", null);
        GatewayExchangeContext.put(exchange, ctx);

        filter.filter(exchange, chain -> Mono.empty()).block();

        TestIo.input("contextIp", "10.0.0.9");
        TestIo.output("rateLimitKey", service.keys.isEmpty() ? "" : service.keys.get(0));
        assertEquals(1, service.keys.size());
        assertTrue(service.keys.get(0).contains("10.0.0.9"));
        assertFalse(service.keys.get(0).contains("127.0.0.1"));
    }

}
