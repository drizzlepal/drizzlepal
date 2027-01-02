package com.drizzlepal.commons.gateway.filter;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import com.drizzlepal.commons.gateway.config.SpecHeaders;
import com.drizzlepal.commons.logging.LogContext;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MvcGatewayFilterDomainServiceTest {

    @Test
    void shouldPopulateAndClearRequestContext() throws Exception {
        RequestContextFilterOrder01 filter = new RequestContextFilterOrder01();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/admin/x");
        request.addHeader(SpecHeaders.TRACE_ID, "tid-mvc");
        request.addHeader(SpecHeaders.DEVICE_ID, "device-1");
        request.addHeader(SpecHeaders.USER_AGENT, "junit");
        request.setRemoteAddr("8.8.8.8");
        final String[] captured = new String[4];
        FilterChain chain = (req, res) -> {
            captured[0] = LogContext.getTraceId().orElse(null);
            captured[1] = LogContext.getDeviceId().orElse(null);
            captured[2] = LogContext.getHttpPath().orElse(null);
            captured[3] = LogContext.getRemoteClientIp().orElse(null);
        };
        TestIo.input("uri", "/api/admin/x");
        filter.doFilter(request, new MockHttpServletResponse(), chain);
        TestIo.output("traceId", captured[0]);
        assertEquals("tid-mvc", captured[0]);
        assertEquals("device-1", captured[1]);
        assertEquals("/api/admin/x", captured[2]);
        assertEquals("8.8.8.8", captured[3]);
        assertTrue(LogContext.getTraceId().isEmpty());
        assertTrue(LogContext.getRemoteClientIp().isEmpty());
    }

    @Test
    void shouldRunNonHttpRequestThroughChain() throws Exception {
        RequestContextFilterOrder01 filter = new RequestContextFilterOrder01();
        ServletRequest request = mock(ServletRequest.class);
        ServletResponse response = mock(ServletResponse.class);
        boolean[] invoked = { false };
        FilterChain chain = (req, res) -> invoked[0] = true;
        TestIo.input("requestType", "non-http");
        filter.doFilter(request, response, chain);
        TestIo.output("invoked", invoked[0]);
        assertTrue(invoked[0]);
    }

    @Test
    void shouldRunAccessLogFilter() throws Exception {
        AccessLogFilterOrder02 filter = new AccessLogFilterOrder02();
        boolean[] invoked = { false };
        FilterChain chain = (req, res) -> invoked[0] = true;
        TestIo.input("filter", "access-log");
        filter.doFilter(new MockHttpServletRequest("GET", "/api/contents"), new MockHttpServletResponse(), chain);
        TestIo.output("invoked", invoked[0]);
        assertTrue(invoked[0]);
    }

}
