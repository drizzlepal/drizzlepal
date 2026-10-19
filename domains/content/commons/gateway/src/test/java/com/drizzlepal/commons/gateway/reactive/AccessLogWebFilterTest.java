package com.drizzlepal.commons.gateway.reactive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import com.drizzlepal.commons.gateway.context.GatewayRequestContext;
import com.drizzlepal.commons.logging.LogMarkers;
import com.drizzlepal.commons.test.TestIo;

import reactor.core.publisher.Mono;

class AccessLogWebFilterTest {

    private static final Logger ACCESS_LOGGER = (Logger) LoggerFactory.getLogger(AccessLogWebFilter.class);

    private ListAppender<ILoggingEvent> appender;

    @BeforeEach
    void attachAppender() {
        appender = new ListAppender<>();
        appender.start();
        ACCESS_LOGGER.addAppender(appender);
        ACCESS_LOGGER.setLevel(Level.INFO);
    }

    @AfterEach
    void detachAppender() {
        ACCESS_LOGGER.detachAppender(appender);
        ACCESS_LOGGER.setLevel(null);
    }

    @Test
    void logsAccessAfterChainCompletes() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/test").header("X-Forwarded-For", "1.2.3.4")
                .header("X-Trace-Id", "tid-log").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        exchange.getResponse().setStatusCode(HttpStatus.CREATED);
        AccessLogWebFilter filter = new AccessLogWebFilter();

        filter.filter(exchange, chain -> {
            GatewayRequestContext ctx = new GatewayRequestContext("GET", "/api/test", "1.2.3.4", "tid-log", null);
            GatewayExchangeContext.put(chain, ctx);
            return Mono.empty();
        }).block();

        TestIo.input("uri", "/api/test");
        TestIo.output("logCount", appender.list.size());
        TestIo.output("marker", appender.list.isEmpty() ? "" : appender.list.get(0).getMarker().getName());
        TestIo.output("message", appender.list.isEmpty() ? "" : appender.list.get(0).getFormattedMessage());
        assertEquals(1, appender.list.size());
        assertTrue(appender.list.get(0).getMarker().equals(LogMarkers.INTERFACE));
        String message = appender.list.get(0).getFormattedMessage();
        assertTrue(message.contains("ACCESS GET /api/test"));
        assertTrue(message.contains("status=201"));
        assertTrue(message.contains("ip=1.2.3.4"));
        assertTrue(message.contains("traceId=tid-log"));
    }

    @Test
    void fallsBackToExchangeRequestWhenNoContext() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/fallback").header("X-Forwarded-For", "5.6.7.8")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        exchange.getResponse().setStatusCode(HttpStatus.OK);
        AccessLogWebFilter filter = new AccessLogWebFilter();

        filter.filter(exchange, chain -> Mono.empty()).block();

        TestIo.input("uri", "/api/fallback");
        TestIo.output("logCount", appender.list.size());
        TestIo.output("message", appender.list.isEmpty() ? "" : appender.list.get(0).getFormattedMessage());
        assertEquals(1, appender.list.size());
        String message = appender.list.get(0).getFormattedMessage();
        assertTrue(message.contains("ACCESS GET /api/fallback"));
        assertTrue(message.contains("ip=5.6.7.8"));
    }

}
