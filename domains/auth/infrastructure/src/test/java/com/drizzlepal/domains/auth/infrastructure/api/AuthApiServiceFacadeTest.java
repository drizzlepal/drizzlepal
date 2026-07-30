package com.drizzlepal.domains.auth.infrastructure.api;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.drizzlepal.domains.auth.api.command.ApiGetAuthenticationInfoCommand;
import com.drizzlepal.domains.auth.api.result.ApiAuthenticationInfoResult;
import com.drizzlepal.domains.auth.application.service.AuthApplicationService;
import com.drizzlepal.domains.auth.application.service.command.GetAuthenticationInfoCommand;
import com.drizzlepal.domains.auth.application.service.result.AuthenticationInfoResult;

@ExtendWith(MockitoExtension.class)
class AuthApiServiceFacadeTest {

    @Mock
    private AuthApplicationService authApplicationService;

    private AuthApiServiceFacade facade;

    @BeforeEach
    void setUp() {
        facade = new AuthApiServiceFacade(authApplicationService);
    }

    @Test
    void getAuthenticationInfo_shouldDelegateAndMapResult() {
        String accessToken = "test-access-token";
        ApiGetAuthenticationInfoCommand command = new ApiGetAuthenticationInfoCommand(accessToken);

        AuthenticationInfoResult serviceResult = new AuthenticationInfoResult("user-1", "testuser", "session-1",
                Set.of("role-1"), Set.of("perm-1"), Set.of("res-1"));

        when(authApplicationService.getAuthenticationInfo(any(GetAuthenticationInfoCommand.class)))
                .thenReturn(serviceResult);

        ApiAuthenticationInfoResult result = facade.getAuthenticationInfo(command);

        assertNotNull(result);
        assertEquals("user-1", result.getUserId());
        assertEquals("testuser", result.getUsername());
        assertEquals("session-1", result.getSessionId());
        assertEquals(Set.of("role-1"), result.getRoleIds());
        assertEquals(Set.of("perm-1"), result.getPermissionIds());
        assertEquals(Set.of("res-1"), result.getResourceIds());

        verify(authApplicationService).getAuthenticationInfo(argThat(cmd -> cmd.getAccessToken().equals(accessToken)));
    }

}
