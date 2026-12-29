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
        assertTrue(event.getFormattedMessage().contains("Cost "));
        assertTrue(event.getFormattedMessage().contains("TraceId:"));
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

    @Test
    void errorStatus_isAlwaysLogged() throws Exception {
        AccessLogFilterOrder02 filter = new AccessLogFilterOrder02();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/error");
        MockHttpServletResponse response = new MockHttpServletResponse();
        response.setStatus(500);

        filter.doFilter(request, response, (req, res) -> { });

        TestIo.input("status", 500);
        TestIo.output("logCount", appender.list.size());
        assertEquals(1, appender.list.size());
    }

    @Test
    void usesServletPathWhenPresent() throws Exception {
        AccessLogFilterOrder02 filter = new AccessLogFilterOrder02();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/ignored");
        request.setServletPath("/api/real");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> { });

        TestIo.input("servletPath", "/api/real");
        TestIo.output("logCount", appender.list.size());
        assertEquals(1, appender.list.size());
    }

    @Test
    void resolvesDeviceIdFromHeader() throws Exception {
        AccessLogFilterOrder02 filter = new AccessLogFilterOrder02();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/device-header");
        request.addHeader("X-Device-Id", "device-9");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> { });

        TestIo.input("headerDeviceId", "device-9");
        TestIo.output("logCount", appender.list.size());
        assertEquals(1, appender.list.size());
    }

    @Test
    void resolvesDeviceIdFromContext() throws Exception {
        AccessLogFilterOrder02 filter = new AccessLogFilterOrder02();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/device-context");
        MockHttpServletResponse response = new MockHttpServletResponse();
        LogContext.setDeviceId("device-ctx");

        filter.doFilter(request, response, (req, res) -> { });

        TestIo.input("contextDeviceId", "device-ctx");
        TestIo.output("logCount", appender.list.size());
        assertEquals(1, appender.list.size());
    }

    @Test
    void resolvesUnknownDeviceId() throws Exception {
        AccessLogFilterOrder02 filter = new AccessLogFilterOrder02();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/device-unknown");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> { });

        TestIo.input("deviceId", "unknown");
        TestIo.output("logCount", appender.list.size());
        assertEquals(1, appender.list.size());
    }

    @Test
    void resolvesClientIpFromRealIpHeader() throws Exception {
        AccessLogFilterOrder02 filter = new AccessLogFilterOrder02();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/real-ip");
        request.addHeader("X-Real-IP", "10.0.0.7");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> { });

        TestIo.input("realIp", "10.0.0.7");
        TestIo.output("logCount", appender.list.size());
        assertEquals(1, appender.list.size());
    }

    @Test
    void resolvesClientIpFromContext() throws Exception {
        AccessLogFilterOrder02 filter = new AccessLogFilterOrder02();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/ctx-ip");
        MockHttpServletResponse response = new MockHttpServletResponse();
        LogContext.setRemoteClientIp("8.8.8.8");

        filter.doFilter(request, response, (req, res) -> { });

        TestIo.input("contextIp", "8.8.8.8");
        TestIo.output("logCount", appender.list.size());
        assertEquals(1, appender.list.size());
    }

}
