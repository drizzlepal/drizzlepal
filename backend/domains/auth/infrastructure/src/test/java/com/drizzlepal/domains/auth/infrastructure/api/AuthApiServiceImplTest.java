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

import com.drizzlepal.domains.auth.api.command.GetAuthenticationInfoRpcApiCommand;
import com.drizzlepal.domains.auth.api.command.ResolveResourceAccessRpcApiCommand;
import com.drizzlepal.domains.auth.api.result.AuthenticationInfoRpcApiResult;
import com.drizzlepal.domains.auth.api.result.ResourceAccessRpcApiResult;
import com.drizzlepal.domains.auth.application.service.AuthAppService;
import com.drizzlepal.domains.auth.application.service.AuthorizationAppService;
import com.drizzlepal.domains.auth.application.dto.AuthenticationInfoAppDto;
import com.drizzlepal.domains.auth.application.dto.GetAuthenticationInfoAppDto;
import com.drizzlepal.domains.auth.application.dto.ResourceAccessAppDto;
import com.drizzlepal.domains.auth.domain.model.valueobject.DataAccessScopeDomainValueObj;
import com.drizzlepal.domains.auth.domain.repository.UserRepositoryDomainRepository;
import com.drizzlepal.commons.test.TestIo;

@ExtendWith(MockitoExtension.class)
class AuthApiServiceImplTest {

    @Mock
    private AuthAppService authApplicationService;

    @Mock
    private AuthorizationAppService authorizationService;

    @Mock
    private UserRepositoryDomainRepository userRepository;

    private AuthInfraApi impl;

    @BeforeEach
    void setUp() {
        impl = new AuthInfraApi(authApplicationService, authorizationService, userRepository);
    }

    @Test
    void getAuthenticationInfo_shouldDelegateAndMapResult() {
        String accessToken = "test-access-token";
        GetAuthenticationInfoRpcApiCommand command = new GetAuthenticationInfoRpcApiCommand(accessToken);

        AuthenticationInfoAppDto serviceResult = new AuthenticationInfoAppDto("user-1", "testuser", "session-1",
                Set.of("role-1"), Set.of("perm-1"), Set.of("res-1"));

        when(authApplicationService.getAuthenticationInfo(any(GetAuthenticationInfoAppDto.class)))
                .thenReturn(serviceResult);

        AuthenticationInfoRpcApiResult result = impl.getAuthenticationInfo(command);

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
        DataAccessScopeDomainValueObj scope = new DataAccessScopeDomainValueObj(true, Set.of("c1"), Set.of(), Set.of(),
                Set.of());
        when(authorizationService.resolveResourceAccess("user-1", "api.admin.tags.page"))
                .thenReturn(new ResourceAccessAppDto(true, scope));

        ResourceAccessRpcApiResult result = impl
                .resolveResourceAccess(new ResolveResourceAccessRpcApiCommand("user-1", "api.admin.tags.page"));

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
                .thenReturn(new ResourceAccessAppDto(false, null));

        ResourceAccessRpcApiResult result = impl
                .resolveResourceAccess(new ResolveResourceAccessRpcApiCommand("user-1", "api.admin.tags.page"));

        TestIo.input("userId", "user-1");
        TestIo.input("resourceId", "api.admin.tags.page");
        TestIo.output("granted", result.isGranted());
        assertFalse(result.isGranted());
        assertFalse(result.isScopeConfigured());
        assertTrue(result.getCategoryWhitelist().isEmpty());
    }

}
