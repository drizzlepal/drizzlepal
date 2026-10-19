package com.drizzlepal.commons.gateway.reactive;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;

import com.drizzlepal.commons.gateway.context.GatewayRequestContext;
import com.drizzlepal.commons.gateway.service.ReactiveTrafficStatisticsService;
import com.drizzlepal.commons.test.TestIo;

import reactor.core.publisher.Mono;

class TrafficStatWebFilterTest {

    /** 记录统计上报的参数。 */
    private static final class RecordingReactiveStatisticsService extends ReactiveTrafficStatisticsService {

        private final List<String[]> records = new ArrayList<>();

        private RecordingReactiveStatisticsService() {
            super(null);
        }

        @Override
        public Mono<Long> record(String method, String path, int status) {
            records.add(new String[]{ method, path, String.valueOf(status) });
            return Mono.just(1L);
        }

    }

    @Test
    void recordsMethodPathAndStatusAfterChain() {
        RecordingReactiveStatisticsService statisticsService = new RecordingReactiveStatisticsService();
        MockServerHttpRequest request = MockServerHttpRequest.post("/api/tags").header("X-Forwarded-For", "10.0.0.1")
                .header("X-Trace-Id", "tid-stat").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        exchange.getResponse().setStatusCode(HttpStatus.NOT_FOUND);
        TrafficStatWebFilter filter = new TrafficStatWebFilter(statisticsService);

        filter.filter(exchange, chain -> {
            GatewayRequestContext ctx = new GatewayRequestContext("POST", "/api/tags", "10.0.0.1", "tid-stat", null);
            GatewayExchangeContext.put(chain, ctx);
            return Mono.empty();
        }).block();

        TestIo.input("uri", "/api/tags");
        TestIo.output("recordCount", statisticsService.records.size());
        TestIo.output("method", statisticsService.records.isEmpty() ? "" : statisticsService.records.get(0)[0]);
        TestIo.output("path", statisticsService.records.isEmpty() ? "" : statisticsService.records.get(0)[1]);
        TestIo.output("status", statisticsService.records.isEmpty() ? "" : statisticsService.records.get(0)[2]);
        assertEquals(1, statisticsService.records.size());
        assertEquals("POST", statisticsService.records.get(0)[0]);
        assertEquals("/api/tags", statisticsService.records.get(0)[1]);
        assertEquals("404", statisticsService.records.get(0)[2]);
    }

    @Test
    void fallsBackToExchangeRequestWhenNoContext() {
        RecordingReactiveStatisticsService statisticsService = new RecordingReactiveStatisticsService();
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/fallback").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        exchange.getResponse().setStatusCode(HttpStatus.OK);
        TrafficStatWebFilter filter = new TrafficStatWebFilter(statisticsService);

        filter.filter(exchange, chain -> Mono.empty()).block();

        TestIo.input("uri", "/api/fallback");
        TestIo.output("recordCount", statisticsService.records.size());
        TestIo.output("method", statisticsService.records.isEmpty() ? "" : statisticsService.records.get(0)[0]);
        assertEquals(1, statisticsService.records.size());
        assertEquals("GET", statisticsService.records.get(0)[0]);
        assertEquals("/api/fallback", statisticsService.records.get(0)[1]);
        assertEquals("200", statisticsService.records.get(0)[2]);
    }

}
