package com.drizzlepal.domains.schedule.infrastructure.port;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.auth.api.command.ResolveResourceAccessRpcApiCommand;
import com.drizzlepal.domains.auth.api.result.ResourceAccessRpcApiResult;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** AuthScheduleAuthorizationInfraPort 单元测试。 */
class AuthScheduleAuthorizationInfraPortTest {

    @Test
    void ensureResourceGranted_shouldPassWhenGranted() {
        AuthRpcApi authApiService = mock(AuthRpcApi.class);
        ResourceAccessRpcApiResult result = new ResourceAccessRpcApiResult(true, false, false,
                null, null, null, null, null, null, null, null, null, null);
        when(authApiService.resolveResourceAccess(any(ResolveResourceAccessRpcApiCommand.class)))
                .thenReturn(result);

        AuthScheduleAuthorizationInfraPort port = new AuthScheduleAuthorizationInfraPort();
        ReflectionTestUtils.setField(port, "authApiService", authApiService);

        TestIo.input("userId", "user-1");
        TestIo.input("resourceId", "api.admin.schedules.detail");
        port.ensureResourceGranted("user-1", "api.admin.schedules.detail");
        TestIo.output("granted", true);
    }

    @Test
    void ensureResourceGranted_shouldThrowWhenNotGranted() {
        AuthRpcApi authApiService = mock(AuthRpcApi.class);
        ResourceAccessRpcApiResult result = new ResourceAccessRpcApiResult(false, false, false,
                null, null, null, null, null, null, null, null, null, null);
        when(authApiService.resolveResourceAccess(any(ResolveResourceAccessRpcApiCommand.class)))
                .thenReturn(result);

        AuthScheduleAuthorizationInfraPort port = new AuthScheduleAuthorizationInfraPort();
        ReflectionTestUtils.setField(port, "authApiService", authApiService);

        TestIo.input("userId", "user-1");
        TestIo.input("resourceId", "api.admin.schedules.delete");
        assertThrows(AccessDeniedException.class,
                () -> port.ensureResourceGranted("user-1", "api.admin.schedules.delete"));
        TestIo.output("exceptionThrown", true);
    }

}
