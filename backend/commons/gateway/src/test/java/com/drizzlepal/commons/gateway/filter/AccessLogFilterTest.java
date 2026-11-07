package com.drizzlepal.commons.gateway.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

import com.drizzlepal.commons.gateway.util.GatewayLogUtils;
import com.drizzlepal.commons.gateway.util.RemoteAddressResolver;
import com.drizzlepal.commons.logging.LogContext;
import com.drizzlepal.commons.logging.LogMarkers;
import com.drizzlepal.commons.test.TestIo;

class AccessLogFilterTest {

    private static final Logger TRACE_LOGGER = (Logger) LoggerFactory.getLogger(GatewayLogUtils.class);

    private ListAppender<ILoggingEvent> appender;

    @BeforeEach
    void attachAppender() {
        appender = new ListAppender<>();
        appender.start();
        TRACE_LOGGER.addAppender(appender);
        TRACE_LOGGER.setLevel(Level.INFO);
    }

    @AfterEach
    void detachAppender() {
        TRACE_LOGGER.detachAppender(appender);
        TRACE_LOGGER.setLevel(null);
        LogContext.clear();
    }

    @Test
    void logsTraceLogAfterChain() throws Exception {
        AccessLogFilterOrder02 filter = new AccessLogFilterOrder02();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/test");
        MockHttpServletResponse response = new MockHttpServletResponse();
        response.setStatus(201);
        boolean[] chainInvoked = { false };

        filter.doFilter(request, response, (req, res) -> chainInvoked[0] = true);

        TestIo.input("uri", "/api/test");
        TestIo.input("status", response.getStatus());
        TestIo.output("chainInvoked", chainInvoked[0]);
        TestIo.output("logCount", appender.list.size());
        TestIo.output("marker", appender.list.isEmpty() ? "" : appender.list.get(0).getMarker().getName());
        assertEquals(1, appender.list.size());
        ILoggingEvent event = appender.list.get(0);
        assertTrue(event.getMarker().equals(LogMarkers.TRACE));
        assertEquals(Level.INFO, event.getLevel());
        assertTrue(event.getFormattedMessage().contains("链路追踪日志"));
        assertTrue(event.getFormattedMessage().contains("耗时"));
    }

    @Test
    void resolvesClientIpFromForwardedHeader() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/x");
        request.addHeader("X-Forwarded-For", "10.0.0.9, 10.0.0.1");
        request.setRemoteAddr("192.168.1.5");

        String resolved = RemoteAddressResolver.resolve(request);

        TestIo.input("forwardedFor", "10.0.0.9, 10.0.0.1");
        TestIo.output("resolvedIp", resolved);
        assertEquals("10.0.0.9", resolved);
    }

    @Test
    void resolvesClientIpFromRemoteAddrWhenNoHeader() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/y");
        request.setRemoteAddr("192.168.1.5");

        String resolved = RemoteAddressResolver.resolve(request);

        TestIo.input("remoteAddr", "192.168.1.5");
        TestIo.output("resolvedIp", resolved);
        assertEquals("192.168.1.5", resolved);
    }

}
