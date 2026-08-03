package com.drizzlepal.commons.filter.web;

import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link AuthorizationHeaderFilter} 测试：请求进入时建立 Authorization 上下文，请求结束后清理。
 */
class AuthorizationHeaderFilterTest {

    @AfterEach
    void tearDown() {
        AuthorizationHeaderContext.clear();
    }

    @Test
    void shouldStoreAuthorizationDuringRequest() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/auth/info");
        request.addHeader(AuthorizationHeaderContext.HTTP_HEADER, "Bearer token-1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        AtomicReference<String> inside = new AtomicReference<>();
        AuthorizationHeaderFilter filter = new AuthorizationHeaderFilter();
        filter.doFilter(request, response, (req, res) -> inside.set(AuthorizationHeaderContext.get()));

        TestIo.input("authorization", "Bearer token-1");
        TestIo.output("inside", inside.get());
        TestIo.output("after", AuthorizationHeaderContext.get());
        assertEquals("Bearer token-1", inside.get());
        assertNull(AuthorizationHeaderContext.get());
    }

    @Test
    void shouldClearWhenChainThrows() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/auth/error");
        request.addHeader(AuthorizationHeaderContext.HTTP_HEADER, "Bearer token-2");
        MockHttpServletResponse response = new MockHttpServletResponse();

        AuthorizationHeaderFilter filter = new AuthorizationHeaderFilter();
        assertThrows(RuntimeException.class, () -> filter.doFilter(request, response, (req, res) -> {
            throw new IllegalStateException("boom");
        }));

        TestIo.input("authorization", "Bearer token-2");
        TestIo.output("after", AuthorizationHeaderContext.get());
        assertNull(AuthorizationHeaderContext.get());
    }

}
