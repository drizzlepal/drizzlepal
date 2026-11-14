package com.drizzlepal.domains.risk.infrastructure.port;

import java.lang.reflect.Field;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.auth.api.command.ResolveResourceAccessRpcApiCommand;
import com.drizzlepal.domains.auth.api.result.ResourceAccessRpcApiResult;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** 授权端口单元测试：覆盖 isResourceGranted/ensureResourceGranted 分支。 */
class RiskAuthAuthorizationInfraPortTest {

    private static final String USER_ID = "user-1";
    private static final String RESOURCE_ID = "api.admin.risk.rules.page";

    private RiskAuthAuthorizationInfraPort newPort(AuthRpcApi authApi) throws Exception {
        RiskAuthAuthorizationInfraPort port = new RiskAuthAuthorizationInfraPort();
        Field field = RiskAuthAuthorizationInfraPort.class.getDeclaredField("authApiService");
        field.setAccessible(true);
        field.set(port, authApi);
        return port;
    }

    @Test
    void isResourceGranted_grantedTrue_shouldReturnTrue() throws Exception {
        AuthRpcApi authApi = mock(AuthRpcApi.class);
        when(authApi.resolveResourceAccess(any(ResolveResourceAccessRpcApiCommand.class)))
                .thenReturn(new ResourceAccessRpcApiResult(true, false, false, List.of(), List.of(), List.of(),
                        List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of()));

        RiskAuthAuthorizationInfraPort port = newPort(authApi);

        TestIo.input("userId", USER_ID);
        TestIo.input("resourceId", RESOURCE_ID);
        TestIo.output("result", true);

        assertTrue(port.isResourceGranted(USER_ID, RESOURCE_ID));
    }

    @Test
    void isResourceGranted_grantedFalse_shouldReturnFalse() throws Exception {
        AuthRpcApi authApi = mock(AuthRpcApi.class);
        when(authApi.resolveResourceAccess(any(ResolveResourceAccessRpcApiCommand.class)))
                .thenReturn(new ResourceAccessRpcApiResult(false, false, false, List.of(), List.of(), List.of(),
                        List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of()));

        RiskAuthAuthorizationInfraPort port = newPort(authApi);

        TestIo.input("userId", USER_ID);
        TestIo.input("resourceId", RESOURCE_ID);
        TestIo.output("result", false);

        assertFalse(port.isResourceGranted(USER_ID, RESOURCE_ID));
    }

    @Test
    void isResourceGranted_nullResult_shouldReturnFalse() throws Exception {
        AuthRpcApi authApi = mock(AuthRpcApi.class);
        when(authApi.resolveResourceAccess(any(ResolveResourceAccessRpcApiCommand.class))).thenReturn(null);

        RiskAuthAuthorizationInfraPort port = newPort(authApi);

        TestIo.input("userId", USER_ID);
        TestIo.input("resourceId", RESOURCE_ID);
        TestIo.output("result", false);

        assertFalse(port.isResourceGranted(USER_ID, RESOURCE_ID));
    }

    @Test
    void ensureResourceGranted_granted_shouldNotThrow() throws Exception {
        AuthRpcApi authApi = mock(AuthRpcApi.class);
        when(authApi.resolveResourceAccess(any(ResolveResourceAccessRpcApiCommand.class)))
                .thenReturn(new ResourceAccessRpcApiResult(true, false, false, List.of(), List.of(), List.of(),
                        List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of()));

        RiskAuthAuthorizationInfraPort port = newPort(authApi);

        TestIo.input("userId", USER_ID);
        TestIo.input("resourceId", RESOURCE_ID);
        TestIo.output("outcome", "no-exception");

        assertDoesNotThrow(() -> port.ensureResourceGranted(USER_ID, RESOURCE_ID));
    }

    @Test
    void ensureResourceGranted_notGranted_shouldThrowAccessDenied() throws Exception {
        AuthRpcApi authApi = mock(AuthRpcApi.class);
        when(authApi.resolveResourceAccess(any(ResolveResourceAccessRpcApiCommand.class)))
                .thenReturn(new ResourceAccessRpcApiResult(false, false, false, List.of(), List.of(), List.of(),
                        List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of()));

        RiskAuthAuthorizationInfraPort port = newPort(authApi);

        TestIo.input("userId", USER_ID);
        TestIo.input("resourceId", RESOURCE_ID);
        TestIo.output("outcome", "access-denied");

        assertThrows(AccessDeniedException.class, () -> port.ensureResourceGranted(USER_ID, RESOURCE_ID));
    }

    @Test
    void ensureResourceGranted_nullResult_shouldThrowAccessDenied() throws Exception {
        AuthRpcApi authApi = mock(AuthRpcApi.class);
        when(authApi.resolveResourceAccess(any(ResolveResourceAccessRpcApiCommand.class))).thenReturn(null);

        RiskAuthAuthorizationInfraPort port = newPort(authApi);

        TestIo.input("userId", USER_ID);
        TestIo.input("resourceId", RESOURCE_ID);
        TestIo.output("outcome", "access-denied-null");

        assertThrows(AccessDeniedException.class, () -> port.ensureResourceGranted(USER_ID, RESOURCE_ID));
    }

}
