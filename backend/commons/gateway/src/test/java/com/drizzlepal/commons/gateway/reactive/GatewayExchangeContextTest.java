package com.drizzlepal.commons.gateway.reactive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;

import com.drizzlepal.commons.gateway.context.GatewayRequestContext;
import com.drizzlepal.commons.test.TestIo;

class GatewayExchangeContextTest {

    @Test
    void putAndRetrieveContext() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/test").build());
        GatewayRequestContext context = new GatewayRequestContext("GET", "/api/test", "127.0.0.1", "tid-1", null);

        GatewayExchangeContext.put(exchange, context);
        var retrieved = GatewayExchangeContext.from(exchange);

        TestIo.input("path", "/api/test");
        TestIo.output("present", retrieved.isPresent());
        TestIo.output("method", retrieved.map(GatewayRequestContext::getMethod).orElse(""));
        assertEquals(true, retrieved.isPresent());
        assertEquals("GET", retrieved.get().getMethod());
        assertEquals("/api/test", retrieved.get().getPath());
        assertEquals("127.0.0.1", retrieved.get().getClientIp());
        assertEquals("tid-1", retrieved.get().getTraceId());
    }

    @Test
    void returnsEmptyWhenNotSet() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/test").build());

        var retrieved = GatewayExchangeContext.from(exchange);

        TestIo.input("path", "/api/test");
        TestIo.output("present", retrieved.isPresent());
        assertFalse(retrieved.isPresent());
    }

    @Test
    void overwritesExistingContext() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/test").build());
        GatewayRequestContext first = new GatewayRequestContext("GET", "/api/test", "127.0.0.1", "tid-1", null);
        GatewayRequestContext second = new GatewayRequestContext("POST", "/api/test", "10.0.0.1", "tid-2", null);

        GatewayExchangeContext.put(exchange, first);
        GatewayExchangeContext.put(exchange, second);
        var retrieved = GatewayExchangeContext.from(exchange);

        TestIo.input("path", "/api/test");
        TestIo.output("method", retrieved.map(GatewayRequestContext::getMethod).orElse(""));
        TestIo.output("traceId", retrieved.map(GatewayRequestContext::getTraceId).orElse(""));
        assertEquals("POST", retrieved.get().getMethod());
        assertEquals("tid-2", retrieved.get().getTraceId());
    }

}
