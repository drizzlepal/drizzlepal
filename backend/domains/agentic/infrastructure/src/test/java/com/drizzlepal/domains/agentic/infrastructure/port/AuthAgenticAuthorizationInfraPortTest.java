package com.drizzlepal.domains.agentic.infrastructure.port;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.agentic.application.port.AgenticAuthorizationAppPort;
import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.auth.api.command.ResolveResourceAccessRpcApiCommand;
import com.drizzlepal.domains.auth.api.result.ResourceAccessRpcApiResult;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** 基于 Dubbo AuthRpcApi 的 Agentic 域授权端口实现测试。 */
class AuthAgenticAuthorizationInfraPortTest {

    private static ResourceAccessRpcApiResult granted(boolean g) {
        return new ResourceAccessRpcApiResult(g, false, false, null, null, null, null, null, null, null, null, null,
                null);
    }

    @Test
    void isResourceGranted_whenResultGrantedTrue_shouldReturnTrue() {
        AuthRpcApi authApiService = mock(AuthRpcApi.class);
        when(authApiService.resolveResourceAccess(any(ResolveResourceAccessRpcApiCommand.class)))
                .thenReturn(granted(true));

        AgenticAuthorizationAppPort port = new AuthAgenticAuthorizationInfraPort();
        setAuthApiService(port, authApiService);

        TestIo.input("userId", "user-1");
        TestIo.input("resourceId", "api.agentic.providers.create");

        boolean result = port.isResourceGranted("user-1", "api.agentic.providers.create");

        TestIo.output("granted", result);

        assertTrue(result);
    }

    @Test
    void isResourceGranted_whenResultGrantedFalse_shouldReturnFalse() {
        AuthRpcApi authApiService = mock(AuthRpcApi.class);
        when(authApiService.resolveResourceAccess(any(ResolveResourceAccessRpcApiCommand.class)))
                .thenReturn(granted(false));

        AgenticAuthorizationAppPort port = new AuthAgenticAuthorizationInfraPort();
        setAuthApiService(port, authApiService);

        TestIo.input("userId", "user-1");
        TestIo.input("resourceId", "api.agentic.providers.delete");

        boolean result = port.isResourceGranted("user-1", "api.agentic.providers.delete");

        TestIo.output("granted", result);

        assertFalse(result);
    }

    @Test
    void isResourceGranted_whenResultNull_shouldReturnFalse() {
        AuthRpcApi authApiService = mock(AuthRpcApi.class);
        when(authApiService.resolveResourceAccess(any(ResolveResourceAccessRpcApiCommand.class))).thenReturn(null);

        AgenticAuthorizationAppPort port = new AuthAgenticAuthorizationInfraPort();
        setAuthApiService(port, authApiService);

        TestIo.input("userId", "user-1");
        TestIo.input("resourceId", "api.agentic.providers.all");

        boolean result = port.isResourceGranted("user-1", "api.agentic.providers.all");

        TestIo.output("granted", result);

        assertFalse(result);
    }

    @Test
    void ensureResourceGranted_whenGranted_shouldNotThrow() {
        AuthRpcApi authApiService = mock(AuthRpcApi.class);
        when(authApiService.resolveResourceAccess(any(ResolveResourceAccessRpcApiCommand.class)))
                .thenReturn(granted(true));

        AgenticAuthorizationAppPort port = new AuthAgenticAuthorizationInfraPort();
        setAuthApiService(port, authApiService);

        TestIo.input("userId", "user-1");
        TestIo.input("resourceId", "api.agentic.providers.page");

        assertDoesNotThrow(() -> port.ensureResourceGranted("user-1", "api.agentic.providers.page"));

        TestIo.output("result", "no-exception");
    }

    @Test
    void ensureResourceGranted_whenNotGranted_shouldThrowAccessDenied() {
        AuthRpcApi authApiService = mock(AuthRpcApi.class);
        when(authApiService.resolveResourceAccess(any(ResolveResourceAccessRpcApiCommand.class)))
                .thenReturn(granted(false));

        AgenticAuthorizationAppPort port = new AuthAgenticAuthorizationInfraPort();
        setAuthApiService(port, authApiService);

        TestIo.input("userId", "user-1");
        TestIo.input("resourceId", "api.agentic.providers.delete");

        AccessDeniedException ex = assertThrows(AccessDeniedException.class,
                () -> port.ensureResourceGranted("user-1", "api.agentic.providers.delete"));

        TestIo.output("exceptionMessage", ex.getMessage());
        assertNotNull(ex.getMessage());
    }

    private static void setAuthApiService(AgenticAuthorizationAppPort port, AuthRpcApi authApiService) {
        AuthAgenticAuthorizationInfraPort infraPort = (AuthAgenticAuthorizationInfraPort) port;
        try {
            java.lang.reflect.Field field = AuthAgenticAuthorizationInfraPort.class.getDeclaredField("authApiService");
            field.setAccessible(true);
            field.set(infraPort, authApiService);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }
}
