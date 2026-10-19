package com.drizzlepal.commons.gateway.reactive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;

import com.drizzlepal.commons.gateway.context.GatewayRequestContext;
import com.drizzlepal.commons.test.TestIo;

import reactor.core.publisher.Mono;

class RequestContextWebFilterTest {

    @Test
    void buildsContextAndStoresInExchangeAttributes() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/tags").header("X-Forwarded-For", "10.0.0.9")
                .header("X-Trace-Id", "tid-abc").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        RequestContextWebFilter filter = new RequestContextWebFilter();

        filter.filter(exchange, chain -> {
            GatewayRequestContext ctx = GatewayExchangeContext.from(chain).orElse(null);
            TestIo.input("path", "/api/tags");
            TestIo.output("contextPresent", ctx != null);
            TestIo.output("method", ctx == null ? "" : ctx.getMethod());
            TestIo.output("path", ctx == null ? "" : ctx.getPath());
            TestIo.output("clientIp", ctx == null ? "" : ctx.getClientIp());
            TestIo.output("traceId", ctx == null ? "" : ctx.getTraceId());
            assertNotNull(ctx);
            assertEquals("GET", ctx.getMethod());
            assertEquals("/api/tags", ctx.getPath());
            assertEquals("10.0.0.9", ctx.getClientIp());
            assertEquals("tid-abc", ctx.getTraceId());
            return Mono.empty();
        }).block();
    }

    @Test
    void setsTraceIdInRequestHeader() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/test").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        RequestContextWebFilter filter = new RequestContextWebFilter();

        filter.filter(exchange, chain -> {
            String traceId = chain.getRequest().getHeaders().getFirst("X-Trace-Id");
            TestIo.input("path", "/api/test");
            TestIo.output("traceIdHeaderPresent", traceId != null && !traceId.isBlank());
            assertNotNull(traceId);
            assertEquals(true, !traceId.isBlank());
            return Mono.empty();
        }).block();
    }

    @Test
    void usesExistingTraceIdFromHeader() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/test").header("X-Trace-Id", "tid-existing")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        RequestContextWebFilter filter = new RequestContextWebFilter();

        filter.filter(exchange, chain -> {
            GatewayRequestContext ctx = GatewayExchangeContext.from(chain).orElse(null);
            TestIo.input("existingTraceId", "tid-existing");
            TestIo.output("traceId", ctx == null ? "" : ctx.getTraceId());
            assertNotNull(ctx);
            assertEquals("tid-existing", ctx.getTraceId());
            return Mono.empty();
        }).block();
    }

    @Test
    void generatesTraceIdWhenNotProvided() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/test").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        RequestContextWebFilter filter = new RequestContextWebFilter();

        filter.filter(exchange, chain -> {
            GatewayRequestContext ctx = GatewayExchangeContext.from(chain).orElse(null);
            TestIo.input("path", "/api/test");
            TestIo.output("traceIdGenerated", ctx != null && ctx.getTraceId() != null && !ctx.getTraceId().isBlank());
            assertNotNull(ctx);
            assertNotNull(ctx.getTraceId());
            assertEquals(true, !ctx.getTraceId().isBlank());
            return Mono.empty();
        }).block();
    }

}
