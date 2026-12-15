package com.drizzlepal.domains.tool.infrastructure.port;

import java.lang.reflect.Field;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.auth.api.command.ResolveResourceAccessRpcApiCommand;
import com.drizzlepal.domains.auth.api.result.ResourceAccessRpcApiResult;

/** 工具授权端口测试（Mock auth RPC，反射注入）。 */
class AuthToolAuthorizationInfraPortTest {

    private AuthToolAuthorizationInfraPort newPort(boolean granted) throws Exception {
        AuthToolAuthorizationInfraPort port = new AuthToolAuthorizationInfraPort();
        AuthRpcApi authApi = Mockito.mock(AuthRpcApi.class);
        ResourceAccessRpcApiResult result = Mockito.mock(ResourceAccessRpcApiResult.class);
        Mockito.when(result.isGranted()).thenReturn(granted);
        Mockito.when(authApi.resolveResourceAccess(Mockito.any(ResolveResourceAccessRpcApiCommand.class)))
                .thenReturn(result);
        Field field = AuthToolAuthorizationInfraPort.class.getDeclaredField("authApiService");
        field.setAccessible(true);
        field.set(port, authApi);
        return port;
    }

    @Test
    void isResourceGranted_trueAndFalse() throws Exception {
        AuthToolAuthorizationInfraPort truePort = newPort(true);
        AuthToolAuthorizationInfraPort falsePort = newPort(false);

        TestIo.input("userId", "user-1");
        TestIo.output("grantedTrue", truePort.isResourceGranted("user-1", "tool-1"));
        Assertions.assertTrue(truePort.isResourceGranted("user-1", "tool-1"));

        TestIo.output("grantedFalse", falsePort.isResourceGranted("user-1", "tool-1"));
        Assertions.assertFalse(falsePort.isResourceGranted("user-1", "tool-1"));
    }
}
