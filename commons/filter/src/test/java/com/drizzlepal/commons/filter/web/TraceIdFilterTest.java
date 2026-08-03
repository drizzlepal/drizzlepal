package com.drizzlepal.commons.filter.web;

import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import com.drizzlepal.commons.logging.TraceId;
import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link TraceIdFilter} 测试：请求进入时建立并写入 MDC，响应头回写，请求结束清理。
 */
class TraceIdFilterTest {

    @AfterEach
    void tearDown() {
        TraceId.clear();
    }

    @Test
    void shouldReuseIncomingHeaderAndEchoOnResponse() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/auth/login");
        request.addHeader(TraceId.HTTP_HEADER, "incoming-1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        AtomicReference<String> inside = new AtomicReference<>();
        TraceIdFilter filter = new TraceIdFilter();
        filter.doFilter(request, response, (req, res) -> inside.set(TraceId.get()));

        TestIo.input("header", "incoming-1");
        TestIo.output("inside", inside.get());
        TestIo.output("responseHeader", response.getHeader(TraceId.HTTP_HEADER));
        TestIo.output("after", TraceId.get());
        assertEquals("incoming-1", inside.get(), "请求处理期间应使用透传的 traceId");
        assertEquals("incoming-1", response.getHeader(TraceId.HTTP_HEADER), "响应头应回写同源 traceId");
        assertNull(TraceId.get(), "请求结束后应清理 MDC");
    }

    @Test
    void shouldGenerateWhenHeaderAbsentAndClearAfter() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/auth/refresh");
        MockHttpServletResponse response = new MockHttpServletResponse();

        AtomicReference<String> inside = new AtomicReference<>();
        TraceIdFilter filter = new TraceIdFilter();
        filter.doFilter(request, response, (req, res) -> inside.set(TraceId.get()));

        TestIo.input("header", (Object) null);
        TestIo.output("inside", inside.get());
        TestIo.output("responseHeader", response.getHeader(TraceId.HTTP_HEADER));
        TestIo.output("after", TraceId.get());
        assertNotNull(inside.get(), "无透传 header 时应自动生成 traceId");
        assertEquals(32, inside.get().length(), "自动生成应为 32 位");
        assertEquals(inside.get(), response.getHeader(TraceId.HTTP_HEADER), "响应头应回写生成的 traceId");
        assertNull(TraceId.get(), "请求结束后应清理 MDC");
    }

    @Test
    void shouldCleanupEvenWhenChainThrows() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/auth/error");
        MockHttpServletResponse response = new MockHttpServletResponse();

        TraceIdFilter filter = new TraceIdFilter();
        assertThrows(RuntimeException.class, () -> filter.doFilter(request, response, (req, res) -> {
            throw new IllegalStateException("boom");
        }));

        TestIo.input("exception", "boom");
        TestIo.output("after", TraceId.get());
        assertNull(TraceId.get(), "过滤链抛异常时也应清理 MDC");
    }

}
