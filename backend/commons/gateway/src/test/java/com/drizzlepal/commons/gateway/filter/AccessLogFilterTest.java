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

import com.drizzlepal.commons.gateway.util.RemoteAddressResolver;
import com.drizzlepal.commons.logging.LogMarkers;
import com.drizzlepal.commons.test.TestIo;

class AccessLogFilterTest {

    private static final Logger ACCESS_LOGGER = (Logger) LoggerFactory.getLogger(AccessLogFilterOrder02.class);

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
    void logsRequestWithMethodUriStatusAndIp() throws Exception {
        AccessLogFilterOrder02 filter = new AccessLogFilterOrder02();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/test");
        request.addHeader("X-Forwarded-For", "1.2.3.4");
        MockHttpServletResponse response = new MockHttpServletResponse();
        response.setStatus(201);

        filter.doFilter(request, response, (req, res) -> {});

        TestIo.input("uri", "/api/test");
        TestIo.output("logCount", appender.list.size());
        TestIo.output("marker", appender.list.isEmpty() ? "" : appender.list.get(0).getMarker().getName());
        TestIo.output("message", appender.list.isEmpty() ? "" : appender.list.get(0).getFormattedMessage());
        assertEquals(1, appender.list.size());
        ILoggingEvent event = appender.list.get(0);
        assertTrue(event.getMarker().equals(LogMarkers.TRACE));
        String message = event.getFormattedMessage();
        assertTrue(message.contains("ACCESS GET /api/test"));
        assertTrue(message.contains("status=201"));
        assertTrue(message.contains("ip=1.2.3.4"));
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
