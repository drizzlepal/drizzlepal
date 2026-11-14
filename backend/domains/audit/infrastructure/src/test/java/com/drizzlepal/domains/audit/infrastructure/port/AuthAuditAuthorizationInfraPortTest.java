package com.drizzlepal.domains.audit.infrastructure.port;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.drizzlepal.domains.auth.api.result.ResourceAccessRpcApiResult;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.commons.test.TestIo;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * {@link AuthAuditAuthorizationInfraPort} 单元测试：Mock {@link com.drizzlepal.domains.auth.api.AuthRpcApi}，
 * 验证授权判定与拒绝异常路径。
 */
@ExtendWith(MockitoExtension.class)
class AuthAuditAuthorizationInfraPortTest {

    @Mock
    private com.drizzlepal.domains.auth.api.AuthRpcApi authApiService;

    private AuthAuditAuthorizationInfraPort newPort() {
        AuthAuditAuthorizationInfraPort port = new AuthAuditAuthorizationInfraPort();
        ReflectionTestUtils.setField(port, "authApiService", authApiService);
        return port;
    }

    @Test
    void isResourceGranted_shouldReturnTrueWhenGranted() {
        when(authApiService.resolveResourceAccess(any()))
                .thenReturn(new ResourceAccessRpcApiResult(true, false, false,
                        List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                        List.of(), List.of(), List.of()));

        AuthAuditAuthorizationInfraPort port = newPort();

        TestIo.input("userId", "user-1");
        TestIo.input("resourceId", "api.admin.users.page");

        boolean granted = port.isResourceGranted("user-1", "api.admin.users.page");

        TestIo.output("granted", granted);
        assertTrue(granted);
    }

    @Test
    void isResourceGranted_shouldReturnFalseWhenNotGranted() {
        when(authApiService.resolveResourceAccess(any()))
                .thenReturn(new ResourceAccessRpcApiResult(false, false, false,
                        List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                        List.of(), List.of(), List.of()));

        AuthAuditAuthorizationInfraPort port = newPort();

        TestIo.input("userId", "user-1");
        TestIo.input("resourceId", "api.admin.users.page");

        boolean granted = port.isResourceGranted("user-1", "api.admin.users.page");

        TestIo.output("granted", granted);
        assertFalse(granted);
    }

    @Test
    void isResourceGranted_shouldReturnFalseWhenResultNull() {
        when(authApiService.resolveResourceAccess(any())).thenReturn(null);

        AuthAuditAuthorizationInfraPort port = newPort();

        TestIo.input("userId", "user-1");
        TestIo.input("resourceId", "api.admin.users.page");

        boolean granted = port.isResourceGranted("user-1", "api.admin.users.page");

        TestIo.output("granted", granted);
        assertFalse(granted);
    }

    @Test
    void ensureResourceGranted_shouldNotThrowWhenGranted() {
        when(authApiService.resolveResourceAccess(any()))
                .thenReturn(new ResourceAccessRpcApiResult(true, false, false,
                        List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                        List.of(), List.of(), List.of()));

        AuthAuditAuthorizationInfraPort port = newPort();

        TestIo.input("userId", "user-1");
        TestIo.input("resourceId", "api.admin.users.page");

        assertDoesNotThrow(() -> port.ensureResourceGranted("user-1", "api.admin.users.page"));

        TestIo.output("noException", true);
    }

    @Test
    void ensureResourceGranted_shouldThrowWhenNotGranted() {
        when(authApiService.resolveResourceAccess(any()))
                .thenReturn(new ResourceAccessRpcApiResult(false, false, false,
                        List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                        List.of(), List.of(), List.of()));

        AuthAuditAuthorizationInfraPort port = newPort();

        TestIo.input("userId", "user-1");
        TestIo.input("resourceId", "api.admin.users.page");

        assertThrows(AccessDeniedException.class,
                () -> port.ensureResourceGranted("user-1", "api.admin.users.page"));

        TestIo.output("exception", "AccessDeniedException");
    }
}
