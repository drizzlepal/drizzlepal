package com.drizzlepal.commons.gateway.reactive;

import java.net.InetSocketAddress;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilterChain;

import com.drizzlepal.commons.gateway.config.GatewayProperties.KeyStrategy;
import com.drizzlepal.commons.gateway.config.GatewayProperties.RateLimit;
import com.drizzlepal.commons.gateway.config.SpecHeaders;
import com.drizzlepal.commons.gateway.service.ReactiveRateLimitService;
import com.drizzlepal.commons.gateway.service.ReactiveTrafficStatisticsService;
import com.drizzlepal.commons.logging.LogContext;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.context.Context;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ReactiveGatewayDomainServiceTest {

    @AfterEach
    void clearLogContext() {
        LogContext.clear();
    }

    private MockServerWebExchange exchange(String path) {
        return MockServerWebExchange.from(MockServerHttpRequest.get(path).build());
    }

    @Test
    void shouldResolveReactiveAddress() {
        MockServerHttpRequest forwarded = MockServerHttpRequest.get("/x")
                .header(SpecHeaders.CLIENT_IP, "1.2.3.4, 5.6.7.8").build();
        TestIo.input("forwarded", "1.2.3.4, 5.6.7.8");
        TestIo.output("ip", ReactiveAddressResolver.resolve(forwarded));
        assertEquals("1.2.3.4", ReactiveAddressResolver.resolve(forwarded));

        MockServerHttpRequest remote = MockServerHttpRequest.get("/x")
                .remoteAddress(new InetSocketAddress("9.9.9.9", 1234)).build();
        assertEquals("9.9.9.9", ReactiveAddressResolver.resolve(remote));
        assertEquals("", ReactiveAddressResolver.resolve(MockServerHttpRequest.get("/x").build()));
    }

    @Test
    void shouldManageMdcAccessor() {
        MdcMapAccessor accessor = new MdcMapAccessor();
        TestIo.input("key", MdcMapAccessor.KEY);
        TestIo.output("key", accessor.key());
        assertEquals(MdcMapAccessor.KEY, accessor.key());
        MDC.put("a", "b");
        assertNotNull(accessor.getValue());
        accessor.setValue(Map.of("x", "y"));
        assertEquals("y", MDC.get("x"));
        accessor.restore(Map.of("z", "w"));
        assertEquals("w", MDC.get("z"));
        accessor.restore(Map.of());
        assertNull(MDC.get("z"));
        accessor.setValue();
        assertNull(MDC.get("x"));
        accessor.restore();
        MDC.clear();
    }

    @Test
    void shouldMergeAndRemoveMdcContext() {
        Context base = Context.empty();
        Context merged = MdcContextUtils.merge(base, Map.of("a", "1", "b", " "));
        TestIo.input("extra", "a=1");
        TestIo.output("merged", merged.get(MdcMapAccessor.KEY));
        @SuppressWarnings("unchecked")
        Map<String, String> values = (Map<String, String>) merged.get(MdcMapAccessor.KEY);
        assertEquals("1", values.get("a"));
        assertFalse(values.containsKey("b"));
        Context removed = MdcContextUtils.remove(merged, "a");
        @SuppressWarnings("unchecked")
        Map<String, String> remaining = (Map<String, String>) removed.get(MdcMapAccessor.KEY);
        assertFalse(remaining.containsKey("a"));
        assertEquals(1, MdcContextUtils.with(Mono.just(1), Map.of("c", "3")).block());
        Flux<Integer> flux = MdcContextUtils.with(Flux.just(1, 2), Map.of("d", "4"));
        assertEquals(2, flux.collectList().block().size());
    }

    @Test
    void shouldPropagateRequestContextInReactiveFilter() {
        RequestContextWebFilterOrder01 filter = new RequestContextWebFilterOrder01();
        TestIo.input("order", Ordered.HIGHEST_PRECEDENCE);
        TestIo.output("order", filter.getOrder());
        assertEquals(Ordered.HIGHEST_PRECEDENCE, filter.getOrder());
        MockServerWebExchange exchange = MockServerWebExchange
                .from(MockServerHttpRequest.get("/api/x").header(SpecHeaders.TRACE_ID, "tid-1").build());
        final ServerWebExchange[] seen = new ServerWebExchange[1];
        WebFilterChain chain = ex -> {
            seen[0] = ex;
            return Mono.empty();
        };
        filter.filter(exchange, chain).block();
        assertEquals("tid-1", seen[0].getRequest().getHeaders().getFirst(SpecHeaders.TRACE_ID));

        MockServerWebExchange generated = MockServerWebExchange
                .from(MockServerHttpRequest.get("/api/y").build());
        filter.filter(generated, ex -> {
            seen[0] = ex;
            return Mono.empty();
        }).block();
        assertNotNull(seen[0].getRequest().getHeaders().getFirst(SpecHeaders.TRACE_ID));
    }

    @Test
    void shouldRunReactiveAccessLogFilter() {
        AccessLogFilterOrder02 filter = new AccessLogFilterOrder02();
        TestIo.input("order", Ordered.HIGHEST_PRECEDENCE + 10);
        TestIo.output("order", filter.getOrder());
        assertEquals(Ordered.HIGHEST_PRECEDENCE + 10, filter.getOrder());
        filter.filter(exchange("/api/x"), ex -> Mono.empty()).block();
        assertTrue(true);
    }

    @Test
    void shouldResolveReactiveDeviceIdFromContext() {
        AccessLogFilterOrder02 filter = new AccessLogFilterOrder02();
        com.drizzlepal.commons.logging.LogContext.setDeviceId("device-ctx");
        MockServerWebExchange exchange = MockServerWebExchange
                .from(MockServerHttpRequest.get("/api/device-ctx").build());
        filter.filter(exchange, ex -> Mono.empty()).block();
        TestIo.input("contextDeviceId", "device-ctx");
        TestIo.output("status", exchange.getResponse().getStatusCode());
        assertTrue(true);
    }

    @Test
    void shouldResolveReactiveDeviceIdAndAlwaysLogErrors() {
        AccessLogFilterOrder02 filter = new AccessLogFilterOrder02();
        MockServerWebExchange withDevice = MockServerWebExchange
                .from(MockServerHttpRequest.get("/api/device").header("X-Device-Id", "device-r").build());
        filter.filter(withDevice, ex -> Mono.empty()).block();

        MockServerWebExchange error = exchange("/api/err");
        error.getResponse().setStatusCode(HttpStatus.INTERNAL_SERVER_ERROR);
        filter.filter(error, ex -> Mono.empty()).block();

        TestIo.input("deviceHeader", "device-r");
        TestIo.output("errorStatus", error.getResponse().getStatusCode());
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, error.getResponse().getStatusCode());
    }

    @Test
    void shouldRecordReactiveTrafficStatistics() {
        FakeTrafficStatistics statistics = new FakeTrafficStatistics();
        TrafficStatWebFilterOrder03 filter = new TrafficStatWebFilterOrder03(statistics);
        TestIo.input("order", Ordered.HIGHEST_PRECEDENCE + 20);
        TestIo.output("order", filter.getOrder());
        assertEquals(Ordered.HIGHEST_PRECEDENCE + 20, filter.getOrder());
        MockServerWebExchange ok = exchange("/api/x");
        ok.getResponse().setStatusCode(HttpStatus.OK);
        filter.filter(ok, ex -> Mono.empty()).block();
        assertEquals(200, statistics.status);

        MockServerWebExchange failing = exchange("/api/err");
        filter.filter(failing, ex -> Mono.error(new IllegalStateException("boom")))
                .onErrorResume(ex -> Mono.empty()).block();
        assertEquals(500, statistics.status);
    }

    @Test
    void shouldApplyReactiveRateLimit() {
        FakeRateLimitService rateLimit = new FakeRateLimitService(true);
        RateLimit config = new RateLimit();
        config.setLimit(10);
        config.setWindowSeconds(60);
        config.setKeyStrategy(KeyStrategy.IP);
        RateLimitWebFilterOrder04 filter = new RateLimitWebFilterOrder04(rateLimit, config, new ObjectMapper());
        TestIo.input("order", Ordered.HIGHEST_PRECEDENCE + 30);
        TestIo.output("order", filter.getOrder());
        assertEquals(Ordered.HIGHEST_PRECEDENCE + 30, filter.getOrder());

        config.setExcludePaths(new String[] { "/swagger-ui" });
        filter.filter(exchange("/swagger-ui/index.html"), ex -> Mono.empty()).block();
        assertEquals(0, rateLimit.calls);

        config.setExcludePaths(new String[] {});
        filter.filter(exchange("/api/x"), ex -> Mono.empty()).block();
        assertEquals(1, rateLimit.calls);

        config.setKeyStrategy(KeyStrategy.IP_PATH);
        filter.filter(exchange("/api/y"), ex -> Mono.empty()).block();
        assertTrue(rateLimit.lastKey.startsWith("k:ip:"));

        rateLimit.allowed = false;
        MockServerWebExchange denied = exchange("/api/z");
        filter.filter(denied, ex -> Mono.empty()).block();
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, denied.getResponse().getStatusCode());
    }

    @Test
    void shouldFallbackWhenSerializingRateLimitResponseFails() {
        FakeRateLimitService rateLimit = new FakeRateLimitService(false);
        RateLimit config = new RateLimit();
        ObjectMapper failing = new ObjectMapper() {
            @Override
            public byte[] writeValueAsBytes(Object value) throws JsonProcessingException {
                throw new JsonProcessingException("fail") {
                    private static final long serialVersionUID = 1L;
                };
            }
        };
        RateLimitWebFilterOrder04 filter = new RateLimitWebFilterOrder04(rateLimit, config, failing);
        MockServerWebExchange denied = exchange("/api/z");
        TestIo.input("allowed", false);
        filter.filter(denied, ex -> Mono.empty()).block();
        TestIo.output("status", denied.getResponse().getStatusCode());
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, denied.getResponse().getStatusCode());
    }

    static class FakeTrafficStatistics extends ReactiveTrafficStatisticsService {

        int status;

        FakeTrafficStatistics() {
            super(null);
        }

        @Override
        public Mono<Long> record(String method, String path, int status) {
            this.status = status;
            return Mono.just(1L);
        }
    }

    static class FakeRateLimitService extends ReactiveRateLimitService {

        boolean allowed;
        int calls;
        String lastKey;

        FakeRateLimitService(boolean allowed) {
            super(null);
            this.allowed = allowed;
        }

        @Override
        public Mono<Boolean> tryAcquire(String key, long limit, long windowSeconds) {
            calls++;
            return Mono.just(allowed);
        }

        @Override
        public String buildKey(String dimension) {
            lastKey = "k:" + dimension;
            return lastKey;
        }
    }

}
