package com.drizzlepal.domains.message.infrastructure.port;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.auth.api.result.UserBriefRpcApiResult;

/** {@link AuthCommentAuthorInfraPort} 单元测试。 */
class AuthCommentAuthorInfraPortTest {

    @Test
    void displayNames_shouldMapUsernames() throws Exception {
        AuthRpcApi authApiService = mock(AuthRpcApi.class);
        when(authApiService.getUserBriefs(any()))
                .thenReturn(List.of(new UserBriefRpcApiResult("user-1", "admin")));
        AuthCommentAuthorInfraPort port = new AuthCommentAuthorInfraPort();
        setField(port, "authApiService", authApiService);

        TestIo.input("userIds", List.of("user-1"));
        Map<String, String> result = port.displayNames(List.of("user-1"));
        TestIo.output("admin", result.get("user-1"));
        assertEquals("admin", result.get("user-1"));
    }

    @Test
    void displayNames_shouldReturnEmptyForNullAndEmpty() throws Exception {
        AuthRpcApi authApiService = mock(AuthRpcApi.class);
        AuthCommentAuthorInfraPort port = new AuthCommentAuthorInfraPort();
        setField(port, "authApiService", authApiService);

        TestIo.input("userIds", "null");
        assertTrue(port.displayNames(null).isEmpty());
        TestIo.input("userIds", "[]");
        assertTrue(port.displayNames(List.of()).isEmpty());
    }

    @Test
    void displayNames_shouldReturnEmptyWhenAuthFails() throws Exception {
        AuthRpcApi authApiService = mock(AuthRpcApi.class);
        when(authApiService.getUserBriefs(any())).thenThrow(new RuntimeException("auth unavailable"));
        AuthCommentAuthorInfraPort port = new AuthCommentAuthorInfraPort();
        setField(port, "authApiService", authApiService);

        TestIo.input("userIds", List.of("user-1"));
        Map<String, String> result = port.displayNames(List.of("user-1"));
        TestIo.output("resultSize", result.size());
        assertTrue(result.isEmpty());
    }

    private static void setField(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

}
