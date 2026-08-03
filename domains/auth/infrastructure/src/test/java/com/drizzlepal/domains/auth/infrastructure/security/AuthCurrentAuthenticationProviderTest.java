package com.drizzlepal.domains.auth.infrastructure.security;

import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.drizzlepal.commons.security.AuthorizationHeaderUtils;
import com.drizzlepal.commons.security.CurrentAuthentication;
import com.drizzlepal.commons.security.CurrentAuthenticationContext;
import com.drizzlepal.domains.auth.application.service.AuthApplicationService;
import com.drizzlepal.domains.auth.application.service.result.AuthenticationInfoResult;
import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * {@link AuthCurrentAuthenticationProvider} 测试：验证从 Bearer token 懒加载并缓存当前认证信息。
 */
class AuthCurrentAuthenticationProviderTest {

    @AfterEach
    void tearDown() {
        CurrentAuthenticationContext.clear();
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void shouldResolveAuthenticationFromAuthorizationHeader() {
        AuthApplicationService authApplicationService = mock(AuthApplicationService.class);
        when(authApplicationService.getAuthenticationInfo(any())).thenReturn(
                new AuthenticationInfoResult("u1", "tester", "s1", Set.of("r1"), Set.of("p1"), Set.of("res1")));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(AuthorizationHeaderUtils.HTTP_HEADER, "Bearer jwt-token-1");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        AuthCurrentAuthenticationProvider provider = new AuthCurrentAuthenticationProvider(authApplicationService,
                () -> "Bearer jwt-token-1");

        Optional<CurrentAuthentication> result = provider.getCurrentAuthentication();

        TestIo.input("authorization", "Bearer jwt-token-1");
        TestIo.output("present", result.isPresent());
        TestIo.output("userId", result.map(CurrentAuthentication::getUserId).orElse(null));
        assertTrue(result.isPresent());
        assertEquals("u1", result.get().getUserId());
        assertEquals("tester", result.get().getUsername());
        verify(authApplicationService).getAuthenticationInfo(any());
    }

    @Test
    void shouldReturnCachedAuthenticationWithoutReDecoding() {
        AuthApplicationService authApplicationService = mock(AuthApplicationService.class);
        CurrentAuthenticationContext.put(new CurrentAuthentication("u2", "cached", "s2", Set.of(), Set.of(), Set.of()));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(AuthorizationHeaderUtils.HTTP_HEADER, "Bearer jwt-token-2");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        AuthCurrentAuthenticationProvider provider = new AuthCurrentAuthenticationProvider(authApplicationService,
                () -> "Bearer jwt-token-2");

        Optional<CurrentAuthentication> result = provider.getCurrentAuthentication();

        TestIo.input("authorization", "Bearer jwt-token-2");
        TestIo.output("userId", result.map(CurrentAuthentication::getUserId).orElse(null));
        assertTrue(result.isPresent());
        assertEquals("u2", result.get().getUserId());
        verifyNoInteractions(authApplicationService);
    }

    @Test
    void shouldReturnEmptyWhenAuthorizationMissing() {
        AuthApplicationService authApplicationService = mock(AuthApplicationService.class);
        AuthCurrentAuthenticationProvider provider = new AuthCurrentAuthenticationProvider(authApplicationService,
                () -> null);

        Optional<CurrentAuthentication> result = provider.getCurrentAuthentication();

        TestIo.input("authorization", (Object) null);
        TestIo.output("present", result.isPresent());
        assertTrue(result.isEmpty());
        verifyNoInteractions(authApplicationService);
    }

}
