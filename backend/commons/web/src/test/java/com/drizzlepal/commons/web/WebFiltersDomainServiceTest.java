package com.drizzlepal.commons.web;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.drizzlepal.commons.logging.LogContext;
import com.drizzlepal.commons.logging.TraceId;
import com.drizzlepal.commons.security.AnonymousPrincipal;
import com.drizzlepal.commons.security.AuthorizationHeaderUtils;
import com.drizzlepal.commons.security.TokenContext;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class WebFiltersDomainServiceTest {

    @AfterEach
    void cleanup() {
        RequestContextHolder.resetRequestAttributes();
        MDC.clear();
        TokenContext.clear();
    }

    @Test
    void shouldBindAndClearDeviceId() throws Exception {
        DeviceIdFilter filter = new DeviceIdFilter();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/x");
        request.addHeader("X-Device-Id", "device-1");
        String[] captured = new String[1];
        FilterChain chain = (req, res) -> captured[0] = MDC.get("deviceId");
        TestIo.input("header", "device-1");
        filter.doFilter(request, new MockHttpServletResponse(), chain);
        TestIo.output("deviceId", captured[0]);
        assertEquals("device-1", captured[0]);
        assertNull(MDC.get("deviceId"));
    }

    @Test
    void shouldIgnoreBlankDeviceIdAndNonHttpRequest() throws Exception {
        DeviceIdFilter filter = new DeviceIdFilter();
        MockHttpServletRequest blank = new MockHttpServletRequest("GET", "/x");
        blank.addHeader("X-Device-Id", " ");
        boolean[] invoked = { false };
        FilterChain chain = (req, res) -> invoked[0] = true;
        filter.doFilter(blank, new MockHttpServletResponse(), chain);
        assertTrue(invoked[0]);
        assertNull(MDC.get("deviceId"));
        filter.doFilter(mock(ServletRequest.class), mock(ServletResponse.class), chain);
        assertTrue(invoked[0]);
    }

    @Test
    void shouldWriteTraceIdHeaderAndClear() throws Exception {
        TraceIdFilter filter = new TraceIdFilter();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/x");
        request.addHeader(TraceId.HTTP_HEADER, "trace-mvc");
        MockHttpServletResponse response = new MockHttpServletResponse();
        TestIo.input("traceId", "trace-mvc");
        filter.doFilter(request, response, (req, res) -> {
            // no-op
        });
        TestIo.output("header", response.getHeader(TraceId.HTTP_HEADER));
        assertEquals("trace-mvc", response.getHeader(TraceId.HTTP_HEADER));
        assertNull(TraceId.get());
    }

    @Test
    void shouldBindClientIpAndClearAfterRequest() throws Exception {
        TraceIdFilter filter = new TraceIdFilter();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/x");
        request.addHeader("X-Forwarded-For", "203.0.113.5, 10.0.0.1");
        request.addHeader("X-Real-IP", "198.51.100.7");
        request.setRemoteAddr("192.168.1.5");
        String[] captured = new String[1];
        TestIo.input("forwardedFor", "203.0.113.5, 10.0.0.1");
        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> captured[0] = LogContext
                .getRemoteClientIp().orElse(null));
        TestIo.output("clientIp", captured[0]);
        assertEquals("203.0.113.5", captured[0]);
        assertTrue(LogContext.getRemoteClientIp().isEmpty());
    }

    @Test
    void shouldFallbackClientIpToRealIpThenRemoteAddr() throws Exception {
        TraceIdFilter filter = new TraceIdFilter();
        MockHttpServletRequest realIpRequest = new MockHttpServletRequest("GET", "/x");
        realIpRequest.addHeader("X-Real-IP", "198.51.100.7");
        realIpRequest.setRemoteAddr("192.168.1.5");
        String[] captured = new String[2];
        TestIo.input("realIp", "198.51.100.7");
        filter.doFilter(realIpRequest, new MockHttpServletResponse(),
                (req, res) -> captured[0] = LogContext.getRemoteClientIp().orElse(null));
        MockHttpServletRequest remoteAddrRequest = new MockHttpServletRequest("GET", "/x");
        remoteAddrRequest.setRemoteAddr("192.168.1.5");
        filter.doFilter(remoteAddrRequest, new MockHttpServletResponse(),
                (req, res) -> captured[1] = LogContext.getRemoteClientIp().orElse(null));
        TestIo.output("captured", captured[0] + "," + captured[1]);
        assertEquals("198.51.100.7", captured[0]);
        assertEquals("192.168.1.5", captured[1]);
        assertTrue(LogContext.getRemoteClientIp().isEmpty());
    }

    @Test
    void shouldIgnoreBlankClientIpHeadersAndFallback() throws Exception {
        TraceIdFilter filter = new TraceIdFilter();
        MockHttpServletRequest blankHeaders = new MockHttpServletRequest("GET", "/x");
        blankHeaders.addHeader("X-Forwarded-For", "   ");
        blankHeaders.addHeader("X-Real-IP", "  ");
        blankHeaders.setRemoteAddr("");
        String[] captured = new String[1];
        TestIo.input("blankHeaders", true);
        filter.doFilter(blankHeaders, new MockHttpServletResponse(),
                (req, res) -> captured[0] = LogContext.getRemoteClientIp().orElse(null));
        TestIo.output("captured", captured[0]);
        assertNull(captured[0]);
        assertTrue(LogContext.getRemoteClientIp().isEmpty());
    }

    @Test
    void shouldGenerateTraceIdForNonHttpExchange() throws Exception {
        TraceIdFilter filter = new TraceIdFilter();
        filter.doFilter(mock(ServletRequest.class), mock(ServletResponse.class),
                (req, res) -> {
                    // no-op
                });
        assertNull(TraceId.get());
    }

    @Test
    void shouldReadAuthorizationHeaderFromServletContext() {
        ServletCurrentAccessTokenProvider provider = new ServletCurrentAccessTokenProvider();
        TestIo.input("context", "none");
        TestIo.output("header", provider.getAuthorizationHeader());
        assertNull(provider.getAuthorizationHeader());

        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader(AuthorizationHeaderUtils.HTTP_HEADER)).thenReturn("Bearer token");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        assertEquals("Bearer token", provider.getAuthorizationHeader());

        ServletRequestAttributes attributes = mock(ServletRequestAttributes.class);
        when(attributes.getRequest()).thenReturn(null);
        RequestContextHolder.setRequestAttributes(attributes);
        assertNull(provider.getAuthorizationHeader());
    }


    @Test
    void anonymousPrincipal_shouldBindOnReadRequestWithoutToken() throws Exception {
        AnonymousPrincipalFilter filter = new AnonymousPrincipalFilter();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/contents");
        String[] captured = new String[1];
        FilterChain chain = (req, res) -> captured[0] = TokenContext.get() == null ? null
                : TokenContext.get().getUserId();
        TestIo.input("method", "GET");
        TestIo.input("authorization", null);
        filter.doFilter(request, new MockHttpServletResponse(), chain);
        TestIo.output("userId", captured[0]);
        assertEquals(AnonymousPrincipal.USER_ID, captured[0]);
    }

    @Test
    void anonymousPrincipal_shouldBindOnWriteRequestToo() throws Exception {
        // 读/写由 RBAC 资源码决定，不按请求方法区别对待：POST 同样注入匿名主体，
        // 未授权的写会在 @RequirePermission 切面处 403，而不是报「当前用户不存在」。
        AnonymousPrincipalFilter filter = new AnonymousPrincipalFilter();
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/tools/execute");
        String[] captured = new String[1];
        FilterChain chain = (req, res) -> captured[0] = TokenContext.get() == null ? null
                : TokenContext.get().getUserId();
        TestIo.input("method", "POST");
        TestIo.input("path", "/api/tools/execute");
        filter.doFilter(request, new MockHttpServletResponse(), chain);
        TestIo.output("userId", captured[0]);
        assertEquals(AnonymousPrincipal.USER_ID, captured[0]);
    }

    @Test
    void anonymousPrincipal_shouldNotOverrideExistingToken() throws Exception {
        AnonymousPrincipalFilter filter = new AnonymousPrincipalFilter();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/contents");
        request.addHeader("Authorization", "Bearer real-token");
        String[] captured = new String[1];
        FilterChain chain = (req, res) -> captured[0] = TokenContext.get() == null ? "null"
                : TokenContext.get().getUserId();
        TestIo.input("authorization", "Bearer real-token");
        filter.doFilter(request, new MockHttpServletResponse(), chain);
        TestIo.output("userId", captured[0]);
        assertEquals("null", captured[0]);
    }


}
