package com.drizzlepal.domains.auth.infrastructure.api;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.drizzlepal.domains.auth.api.command.ApiGetAuthenticationInfoCommand;
import com.drizzlepal.domains.auth.api.command.ApiResolveResourceAccessCommand;
import com.drizzlepal.domains.auth.api.result.ApiAuthenticationInfoResult;
import com.drizzlepal.domains.auth.api.result.ApiResourceAccessResult;
import com.drizzlepal.domains.auth.application.authorization.AuthorizationService;
import com.drizzlepal.domains.auth.application.authorization.DataAccessScope;
import com.drizzlepal.domains.auth.application.authorization.ResourceAccessResult;
import com.drizzlepal.domains.auth.application.service.AuthApplicationService;
import com.drizzlepal.domains.auth.application.service.command.GetAuthenticationInfoCommand;
import com.drizzlepal.domains.auth.application.service.result.AuthenticationInfoResult;
import com.drizzlepal.domains.auth.domain.repository.UserRepository;
import com.drizzlepal.commons.test.TestIo;

@ExtendWith(MockitoExtension.class)
class AuthApiServiceImplTest {

    @Mock
    private AuthApplicationService authApplicationService;

    @Mock
    private AuthorizationService authorizationService;

    @Mock
    private UserRepository userRepository;

    private AuthApiServiceImpl impl;

    @BeforeEach
    void setUp() {
        impl = new AuthApiServiceImpl(authApplicationService, authorizationService, userRepository);
    }

    @Test
    void getAuthenticationInfo_shouldDelegateAndMapResult() {
        String accessToken = "test-access-token";
        ApiGetAuthenticationInfoCommand command = new ApiGetAuthenticationInfoCommand(accessToken);

        AuthenticationInfoResult serviceResult = new AuthenticationInfoResult("user-1", "testuser", "session-1",
                Set.of("role-1"), Set.of("perm-1"), Set.of("res-1"));

        when(authApplicationService.getAuthenticationInfo(any(GetAuthenticationInfoCommand.class)))
                .thenReturn(serviceResult);

        ApiAuthenticationInfoResult result = impl.getAuthenticationInfo(command);

        TestIo.input("accessToken", accessToken);
        TestIo.output("userId", result.getUserId());
        TestIo.output("username", result.getUsername());
        TestIo.output("sessionId", result.getSessionId());
        TestIo.output("roleIds", result.getRoleIds());
        TestIo.output("permissionIds", result.getPermissionIds());
        TestIo.output("resourceIds", result.getResourceIds());
        assertNotNull(result);
        assertEquals("user-1", result.getUserId());
        assertEquals("testuser", result.getUsername());
        assertEquals("session-1", result.getSessionId());
        assertEquals(Set.of("role-1"), result.getRoleIds());
        assertEquals(Set.of("perm-1"), result.getPermissionIds());
        assertEquals(Set.of("res-1"), result.getResourceIds());

        verify(authApplicationService).getAuthenticationInfo(argThat(cmd -> cmd.getAccessToken().equals(accessToken)));
    }

    @Test
    void resolveResourceAccess_shouldDelegateAndMapGrantedWithScope() {
        DataAccessScope scope = new DataAccessScope(true, Set.of("c1"), Set.of(), Set.of(), Set.of());
        when(authorizationService.resolveResourceAccess("user-1", "api.admin.tags.page"))
                .thenReturn(new ResourceAccessResult(true, scope));

        ApiResourceAccessResult result = impl
                .resolveResourceAccess(new ApiResolveResourceAccessCommand("user-1", "api.admin.tags.page"));

        TestIo.input("userId", "user-1");
        TestIo.input("resourceId", "api.admin.tags.page");
        TestIo.output("granted", result.isGranted());
        TestIo.output("selfOnly", result.isSelfOnly());
        TestIo.output("categoryWhitelist", result.getCategoryWhitelist());
        assertTrue(result.isGranted());
        assertTrue(result.isScopeConfigured());
        assertTrue(result.isSelfOnly());
        assertEquals(List.of("c1"), result.getCategoryWhitelist());
    }

    @Test
    void resolveResourceAccess_shouldMapNotGrantedWithoutScope() {
        when(authorizationService.resolveResourceAccess("user-1", "api.admin.tags.page"))
                .thenReturn(new ResourceAccessResult(false, null));

        ApiResourceAccessResult result = impl
                .resolveResourceAccess(new ApiResolveResourceAccessCommand("user-1", "api.admin.tags.page"));

        TestIo.input("userId", "user-1");
        TestIo.input("resourceId", "api.admin.tags.page");
        TestIo.output("granted", result.isGranted());
        assertFalse(result.isGranted());
        assertFalse(result.isScopeConfigured());
        assertTrue(result.getCategoryWhitelist().isEmpty());
    }

}
