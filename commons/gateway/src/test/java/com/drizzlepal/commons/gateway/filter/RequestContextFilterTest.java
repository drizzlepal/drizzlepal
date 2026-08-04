package com.drizzlepal.commons.gateway.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import com.drizzlepal.commons.gateway.context.GatewayRequestContext;
import com.drizzlepal.commons.logging.TraceId;
import com.drizzlepal.commons.test.TestIo;

class RequestContextFilterTest {

    private static final Logger ACCESS_LOGGER = (Logger) LoggerFactory.getLogger(AccessLogFilter.class);

    private ListAppender<ILoggingEvent> appender;

    @BeforeEach
    void setUp() {
        appender = new ListAppender<>();
        appender.start();
        ACCESS_LOGGER.addAppender(appender);
        ACCESS_LOGGER.setLevel(Level.INFO);
    }

    @AfterEach
    void tearDown() {
        ACCESS_LOGGER.detachAppender(appender);
        ACCESS_LOGGER.setLevel(null);
        TraceId.clear();
        GatewayRequestContext.unbind();
    }

    @Test
    void bindsContextDuringChainAndClearsAfter() throws Exception {
        RequestContextFilter filter = new RequestContextFilter();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/tags");
        request.addHeader("X-Forwarded-For", "10.0.0.9");
        TraceId.put("tid-abc");
        GatewayRequestContext[] seen = new GatewayRequestContext[1];

        filter.doFilter(request, new MockHttpServletResponse(),
                (req, res) -> seen[0] = GatewayRequestContext.current());

        GatewayRequestContext after = GatewayRequestContext.current();

        TestIo.input("uri", "/api/tags");
        TestIo.output("contextSeenDuringChain", seen[0] != null);
        TestIo.output("contextClearedAfterChain", after == null);
        TestIo.output("method", seen[0] == null ? "" : seen[0].getMethod());
        TestIo.output("path", seen[0] == null ? "" : seen[0].getPath());
        TestIo.output("clientIp", seen[0] == null ? "" : seen[0].getClientIp());
        TestIo.output("traceId", seen[0] == null ? "" : seen[0].getTraceId());
        assertNotNull(seen[0]);
        assertEquals("GET", seen[0].getMethod());
        assertEquals("/api/tags", seen[0].getPath());
        assertEquals("10.0.0.9", seen[0].getClientIp());
        assertEquals("tid-abc", seen[0].getTraceId());
        assertNull(after);
    }

    @Test
    void capturesTraceIdFromMdc() throws Exception {
        RequestContextFilter filter = new RequestContextFilter();
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/users");
        request.setRemoteAddr("192.168.1.1");
        TraceId.put("tid-xyz");

        final String[] captured = new String[1];
        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> {
            GatewayRequestContext context = GatewayRequestContext.current();
            captured[0] = context == null ? null : context.getTraceId();
        });

        TestIo.input("traceId", "tid-xyz");
        TestIo.output("capturedTraceId", captured[0]);
        assertEquals("tid-xyz", captured[0]);
    }

    @Test
    void sharesContextWithDownstreamFilters() throws Exception {
        RequestContextFilter contextFilter = new RequestContextFilter();
        AccessLogFilter accessLogFilter = new AccessLogFilter();
        MockHttpServletRequest request = new MockHttpServletRequest("DELETE", "/api/tags/1");
        request.addHeader("X-Forwarded-For", "172.16.0.7");
        TraceId.put("tid-shared");
        MockHttpServletResponse response = new MockHttpServletResponse();

        contextFilter.doFilter(request, response, (req, res) -> accessLogFilter.doFilter(req, res, (r1, r2) -> {}));

        TestIo.input("forwardedFor", "172.16.0.7");
        TestIo.output("logCount", appender.list.size());
        TestIo.output("message", appender.list.isEmpty() ? "" : appender.list.get(0).getFormattedMessage());
        assertEquals(1, appender.list.size());
        String message = appender.list.get(0).getFormattedMessage();
        assertTrue(message.contains("ACCESS DELETE /api/tags/1"));
        assertTrue(message.contains("ip=172.16.0.7"));
        assertTrue(message.contains("traceId=tid-shared"));
    }

}
