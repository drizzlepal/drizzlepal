package com.drizzlepal.domains.tag.infrastructure.port;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.auth.api.command.ResolveResourceAccessRpcApiCommand;
import com.drizzlepal.domains.auth.api.result.ResourceAccessDecisionRpcApiResult;
import com.drizzlepal.domains.auth.api.result.ResourceAccessRpcApiResult;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.tag.application.dto.TagDataScopeAppDto;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class AuthTagAuthorizationInfraPortTest {

    private AuthTagAuthorizationInfraPort newPort(AuthRpcApi authApi) {
        AuthTagAuthorizationInfraPort port = new AuthTagAuthorizationInfraPort();
        ReflectionTestUtils.setField(port, "authApiService", authApi);
        return port;
    }

    private ResourceAccessRpcApiResult grantedResult() {
        return new ResourceAccessRpcApiResult(true, true, false,
                List.of("cat-1"), List.of("cat-2"), List.of("tag-1"), List.of("tag-2"),
                null, null, null, null, null, null);
    }

    @Test
    void ensureResourceGranted_shouldPassWhenGranted() {
        AuthRpcApi authApi = mock(AuthRpcApi.class);
        when(authApi.resolveResourceAccess(any(ResolveResourceAccessRpcApiCommand.class)))
                .thenReturn(grantedResult());

        AuthTagAuthorizationInfraPort port = newPort(authApi);

        TestIo.input("userId", "user-1");
        TestIo.input("resourceId", "resource-1");

        assertDoesNotThrow(() -> port.ensureResourceGranted("user-1", "resource-1"));

        TestIo.output("granted", true);
    }

    @Test
    void ensureResourceGranted_shouldThrowWhenNotGranted() {
        AuthRpcApi authApi = mock(AuthRpcApi.class);
        when(authApi.resolveResourceAccess(any(ResolveResourceAccessRpcApiCommand.class)))
                .thenReturn(new ResourceAccessRpcApiResult(false, true, false, null, null, null, null,
                        null, null, null, null, null, null));

        AuthTagAuthorizationInfraPort port = newPort(authApi);

        TestIo.input("userId", "user-1");
        TestIo.input("resourceId", "resource-1");

        AccessDeniedException ex = assertThrows(AccessDeniedException.class,
                () -> port.ensureResourceGranted("user-1", "resource-1"));
        assertTrue(ex.getMessage().contains("resource-1"));

        TestIo.output("granted", false);
    }

    @Test
    void isResourceGranted_shouldReturnTrueAndFalse() {
        AuthRpcApi authApi = mock(AuthRpcApi.class);
        when(authApi.resolveResourceAccess(any(ResolveResourceAccessRpcApiCommand.class)))
                .thenReturn(grantedResult())
                .thenReturn(new ResourceAccessRpcApiResult(false, true, false, null, null, null, null,
                        null, null, null, null, null, null));

        AuthTagAuthorizationInfraPort port = newPort(authApi);

        TestIo.input("userId", "user-1");

        assertTrue(port.isResourceGranted("user-1", "resource-1"));
        assertFalse(port.isResourceGranted("user-1", "resource-2"));

        TestIo.output("firstGranted", true);
        TestIo.output("secondGranted", false);
    }

    @Test
    void resolveDataScope_shouldReturnDtoWhenGrantedAndScopeConfigured() {
        AuthRpcApi authApi = mock(AuthRpcApi.class);
        when(authApi.resolveResourceAccess(any(ResolveResourceAccessRpcApiCommand.class)))
                .thenReturn(grantedResult());

        AuthTagAuthorizationInfraPort port = newPort(authApi);

        TestIo.input("userId", "user-1");
        TestIo.input("resourceId", "resource-1");

        TagDataScopeAppDto scope = port.resolveDataScope("user-1", "resource-1");

        assertFalse(scope.isSelfOnly());
        assertEquals(Set.of("cat-1"), scope.getCategoryWhitelist());
        assertEquals(Set.of("cat-2"), scope.getCategoryBlacklist());
        assertEquals(Set.of("tag-1"), scope.getTagWhitelist());
        assertEquals(Set.of("tag-2"), scope.getTagBlacklist());

        TestIo.output("scopeReturned", true);
    }

    @Test
    void resolveDataScope_shouldThrowWhenNotGranted() {
        AuthRpcApi authApi = mock(AuthRpcApi.class);
        when(authApi.resolveResourceAccess(any(ResolveResourceAccessRpcApiCommand.class)))
                .thenReturn(new ResourceAccessRpcApiResult(false, true, false, null, null, null, null,
                        null, null, null, null, null, null));

        AuthTagAuthorizationInfraPort port = newPort(authApi);

        TestIo.input("userId", "user-1");
        TestIo.input("resourceId", "resource-1");

        AccessDeniedException ex = assertThrows(AccessDeniedException.class,
                () -> port.resolveDataScope("user-1", "resource-1"));
        assertTrue(ex.getMessage().contains("无权访问资源"));

        TestIo.output("threwNotGranted", true);
    }

    @Test
    void resolveDataScope_shouldThrowWhenScopeNotConfigured() {
        AuthRpcApi authApi = mock(AuthRpcApi.class);
        when(authApi.resolveResourceAccess(any(ResolveResourceAccessRpcApiCommand.class)))
                .thenReturn(new ResourceAccessRpcApiResult(true, false, false, null, null, null, null,
                        null, null, null, null, null, null));

        AuthTagAuthorizationInfraPort port = newPort(authApi);

        TestIo.input("userId", "user-1");
        TestIo.input("resourceId", "resource-1");

        AccessDeniedException ex = assertThrows(AccessDeniedException.class,
                () -> port.resolveDataScope("user-1", "resource-1"));
        assertTrue(ex.getMessage().contains("未配置数据权限策略"));

        TestIo.output("threwNoScope", true);
    }

    @Test
    void ensureTagInScope_shouldPassWhenAllowed() {
        AuthRpcApi authApi = mock(AuthRpcApi.class);
        when(authApi.resolveResourceAccess(any(ResolveResourceAccessRpcApiCommand.class)))
                .thenReturn(grantedResult());

        try (var mocked = mockStatic(ResourceAccessDecisionRpcApiResult.class)) {
            mocked.when(() -> ResourceAccessDecisionRpcApiResult.allowsTag(anyBoolean(), anyString(),
                    anyString(), any(), any(), any(), any(), any(), anyString())).thenReturn(true);

            AuthTagAuthorizationInfraPort port = newPort(authApi);

            TestIo.input("operatorId", "operator-1");
            TestIo.input("tagId", "tag-1");
            TestIo.input("resourceId", "resource-1");

            assertDoesNotThrow(() -> port.ensureTagInScope("operator-1", "tag-1", null, "creator-1", "resource-1"));

            TestIo.output("allowed", true);
        }
    }

    @Test
    void ensureTagInScope_shouldThrowWhenNotAllowed() {
        AuthRpcApi authApi = mock(AuthRpcApi.class);
        when(authApi.resolveResourceAccess(any(ResolveResourceAccessRpcApiCommand.class)))
                .thenReturn(grantedResult());

        try (var mocked = mockStatic(ResourceAccessDecisionRpcApiResult.class)) {
            mocked.when(() -> ResourceAccessDecisionRpcApiResult.allowsTag(anyBoolean(), anyString(),
                    anyString(), any(), any(), any(), any(), any(), anyString())).thenReturn(false);

            AuthTagAuthorizationInfraPort port = newPort(authApi);

            TestIo.input("operatorId", "operator-1");
            TestIo.input("tagId", "tag-1");
            TestIo.input("resourceId", "resource-1");

            AccessDeniedException ex = assertThrows(AccessDeniedException.class,
                    () -> port.ensureTagInScope("operator-1", "tag-1", null, "creator-1", "resource-1"));
            assertTrue(ex.getMessage().contains("授权范围内"));

            TestIo.output("allowed", false);
        }
    }

    @Test
    void ensureTagCategoryInScope_shouldPassWhenAllowed() {
        AuthRpcApi authApi = mock(AuthRpcApi.class);
        when(authApi.resolveResourceAccess(any(ResolveResourceAccessRpcApiCommand.class)))
                .thenReturn(grantedResult());

        try (var mocked = mockStatic(ResourceAccessDecisionRpcApiResult.class)) {
            mocked.when(() -> ResourceAccessDecisionRpcApiResult.allowsTagCategory(anyBoolean(), anyString(),
                    anyString(), any(), any(), anyString())).thenReturn(true);

            AuthTagAuthorizationInfraPort port = newPort(authApi);

            TestIo.input("operatorId", "operator-1");
            TestIo.input("categoryId", "cat-1");
            TestIo.input("resourceId", "resource-1");

            assertDoesNotThrow(() -> port.ensureTagCategoryInScope("operator-1", "cat-1", "creator-1", "resource-1"));

            TestIo.output("allowed", true);
        }
    }

    @Test
    void ensureTagCategoryInScope_shouldThrowWhenNotAllowed() {
        AuthRpcApi authApi = mock(AuthRpcApi.class);
        when(authApi.resolveResourceAccess(any(ResolveResourceAccessRpcApiCommand.class)))
                .thenReturn(grantedResult());

        try (var mocked = mockStatic(ResourceAccessDecisionRpcApiResult.class)) {
            mocked.when(() -> ResourceAccessDecisionRpcApiResult.allowsTagCategory(anyBoolean(), anyString(),
                    anyString(), any(), any(), anyString())).thenReturn(false);

            AuthTagAuthorizationInfraPort port = newPort(authApi);

            TestIo.input("operatorId", "operator-1");
            TestIo.input("categoryId", "cat-1");
            TestIo.input("resourceId", "resource-1");

            AccessDeniedException ex = assertThrows(AccessDeniedException.class,
                    () -> port.ensureTagCategoryInScope("operator-1", "cat-1", "creator-1", "resource-1"));
            assertTrue(ex.getMessage().contains("授权范围内"));

            TestIo.output("allowed", false);
        }
    }

    @Test
    void setOf_shouldReturnEmptySetForNullAndLinkedHashSetForList() {
        AuthRpcApi authApi = mock(AuthRpcApi.class);
        when(authApi.resolveResourceAccess(any(ResolveResourceAccessRpcApiCommand.class)))
                .thenReturn(new ResourceAccessRpcApiResult(true, true, false, null, null, null, null,
                        null, null, null, null, null, null));

        AuthTagAuthorizationInfraPort port = newPort(authApi);

        TestIo.input("userId", "user-1");
        TestIo.input("resourceId", "resource-1");

        TagDataScopeAppDto scope = port.resolveDataScope("user-1", "resource-1");

        assertTrue(scope.getCategoryWhitelist().isEmpty());
        assertTrue(scope.getCategoryBlacklist().isEmpty());
        assertTrue(scope.getTagWhitelist().isEmpty());
        assertTrue(scope.getTagBlacklist().isEmpty());

        TestIo.output("allEmptySets", true);
    }
}
