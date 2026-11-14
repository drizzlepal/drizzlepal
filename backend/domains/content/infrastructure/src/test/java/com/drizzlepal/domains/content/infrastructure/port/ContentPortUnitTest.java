package com.drizzlepal.domains.content.infrastructure.port;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.auth.api.command.ResolveResourceAccessRpcApiCommand;
import com.drizzlepal.domains.auth.api.result.ResourceAccessRpcApiResult;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.content.domain.model.valueobject.TagInfoDomainValueObj;
import com.drizzlepal.domains.tag.api.TagRpcApi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 内容基础设施端口单元测试：覆盖 ObjectStorage/Tika/CommitSync/SpringTransaction/ContentTagQuery/
 * AuthContentAuthor/AuthContentAuthorization 端口的未覆盖方法与分支。
 */
class ContentPortUnitTest {

    // ---------------------------------------------------------------
    // ObjectStorageInfraPort: extractAuthority / replaceUrlHost / buildAttachmentProxyUrl
    // ---------------------------------------------------------------

    @Test
    void buildAttachmentProxyUrl_shouldApplyDefaultAndTrimTrailingSlash() {
        // 默认 baseUrl
        ObjectStorageInfraPort portDefault = new ObjectStorageInfraPort(
                "http://minio:19000", "http://127.0.0.1:19000", null,
                "accessKey", "secretKey", "bucket", 3600);
        TestIo.input("baseUrl", "null");
        TestIo.output("proxyUrl", portDefault.buildAttachmentProxyUrl("c-1", "a-1"));
        assertEquals("/api/contents/c-1/attachments/a-1/raw", portDefault.buildAttachmentProxyUrl("c-1", "a-1"));

        // 尾部斜杠会被去除
        ObjectStorageInfraPort portSlash = new ObjectStorageInfraPort(
                "http://minio:19000", "http://127.0.0.1:19000", "/api/contents/",
                "accessKey", "secretKey", "bucket", 3600);
        TestIo.input("baseUrl", "/api/contents/");
        TestIo.output("proxyUrl2", portSlash.buildAttachmentProxyUrl("c-2", "a-2"));
        assertEquals("/api/contents/c-2/attachments/a-2/raw", portSlash.buildAttachmentProxyUrl("c-2", "a-2"));

        // public-endpoint 为空：extractAuthority 返回 null，replaceUrlHost 不替换
        ObjectStorageInfraPort portNull = new ObjectStorageInfraPort(
                "http://minio:19000", "", "/api/contents",
                "accessKey", "secretKey", "bucket", 3600);
        TestIo.input("publicEndpoint", "");
        TestIo.output("proxyUrl3", portNull.buildAttachmentProxyUrl("c-3", "a-3"));
        assertEquals("/api/contents/c-3/attachments/a-3/raw", portNull.buildAttachmentProxyUrl("c-3", "a-3"));
    }

    // ---------------------------------------------------------------
    // TikaTextExtractionInfraPort: extractText null / exception branches
    // ---------------------------------------------------------------

    @Test
    void extractText_shouldReturnEmptyForNullAndException() {
        TikaTextExtractionInfraPort port = new TikaTextExtractionInfraPort();

        TestIo.input("inputStream", "null");
        String result = port.extractText(null, "text/plain");
        TestIo.output("text", result);
        assertEquals("", result);

        // 非空流：Tika 抛异常时返回 ""
        InputStream badStream = new ByteArrayInputStream(new byte[0]);
        TestIo.input("inputStream", "empty-stream");
        String result2 = port.extractText(badStream, "application/octet-stream");
        TestIo.output("text2", result2);
        assertEquals("", result2);
    }

    // ---------------------------------------------------------------
    // CommitSyncInfraPort: all four callback methods
    // ---------------------------------------------------------------

    @Test
    void commitSync_shouldRunActionOnAfterCommitAndNoopOthers() {
        Runnable action = mock(Runnable.class);
        CommitSyncInfraPort sync = new CommitSyncInfraPort(action);

        TestIo.input("action", "runnable");
        sync.afterCommit();
        TestIo.output("afterCommitCalled", true);
        verify(action).run();

        sync.afterCompletion(0);
        TestIo.output("afterCompletionCalled", true);

        sync.beforeCommit();
        TestIo.output("beforeCommitCalled", true);

        sync.beforeCompletion();
        TestIo.output("beforeCompletionCalled", true);
    }

    // ---------------------------------------------------------------
    // SpringTransactionInfraPort: afterCommit with / without active transaction
    // ---------------------------------------------------------------

    @Test
    void afterCommit_shouldRunDirectlyWhenNoActiveTransaction() {
        PlatformTransactionManager tm = mock(PlatformTransactionManager.class);
        SpringTransactionInfraPort port = new SpringTransactionInfraPort(tm);

        // 没有活跃事务：直接执行
        Runnable directAction = mock(Runnable.class);
        TestIo.input("transactionActive", "false");
        port.afterCommit(directAction);
        TestIo.output("directRun", true);
        verify(directAction).run();
    }

    @Test
    void afterCommit_shouldRegisterSyncWhenTransactionActive() {
        PlatformTransactionManager tm = mock(PlatformTransactionManager.class);
        SpringTransactionInfraPort port = new SpringTransactionInfraPort(tm);

        try (MockedStatic<TransactionSynchronizationManager> tsm =
                     Mockito.mockStatic(TransactionSynchronizationManager.class)) {
            tsm.when(TransactionSynchronizationManager::isSynchronizationActive).thenReturn(true);
            Runnable syncAction = mock(Runnable.class);
            TestIo.input("transactionActive", "true");
            port.afterCommit(syncAction);
            TestIo.output("syncRegistered", true);
            verify(syncAction, never()).run(); // 事务提交后才执行，此处不直接运行
        }
    }

    // ---------------------------------------------------------------
    // ContentTagQueryInfraPort: findByIds null / empty branch
    // ---------------------------------------------------------------

    @Test
    void findByIds_shouldReturnEmptyForNullAndEmpty() throws Exception {
        TagRpcApi tagApiService = mock(TagRpcApi.class);
        ContentTagQueryInfraPort port = new ContentTagQueryInfraPort();
        setField(port, "tagApiService", tagApiService);

        TestIo.input("tagIds", "null");
        List<TagInfoDomainValueObj> result = port.findByIds(null);
        TestIo.output("resultSize", result.size());
        assertTrue(result.isEmpty());

        TestIo.input("tagIds", "[]");
        result = port.findByIds(List.of());
        TestIo.output("resultSize2", result.size());
        assertTrue(result.isEmpty());
    }

    // ---------------------------------------------------------------
    // AuthContentAuthorInfraPort: displayNames null / empty branch
    // ---------------------------------------------------------------

    @Test
    void displayNames_shouldReturnEmptyMapForNullAndEmpty() throws Exception {
        AuthRpcApi authApiService = mock(AuthRpcApi.class);
        AuthContentAuthorInfraPort port = new AuthContentAuthorInfraPort();
        setField(port, "authApiService", authApiService);

        TestIo.input("userIds", "null");
        java.util.Map<String, String> result = port.displayNames(null);
        TestIo.output("resultSize", result.size());
        assertTrue(result.isEmpty());

        TestIo.input("userIds", "[]");
        result = port.displayNames(List.of());
        TestIo.output("resultSize2", result.size());
        assertTrue(result.isEmpty());
    }

    // ---------------------------------------------------------------
    // AuthContentAuthorizationInfraPort: isResourceGranted branches
    // ---------------------------------------------------------------

    @Test
    void isResourceGranted_shouldReturnTrueWhenRpcReturnsGranted() throws Exception {
        AuthRpcApi authApiService = mock(AuthRpcApi.class);
        AuthContentAuthorizationInfraPort port = new AuthContentAuthorizationInfraPort();
        setField(port, "authApiService", authApiService);

        ResourceAccessRpcApiResult grantedResult = new ResourceAccessRpcApiResult(true, false, false,
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of());
        when(authApiService.resolveResourceAccess(any())).thenReturn(grantedResult);

        TestIo.input("userId", "user-1");
        TestIo.input("resourceId", "resource-1");
        boolean granted = port.isResourceGranted("user-1", "resource-1");
        TestIo.output("granted", granted);
        assertTrue(granted);
    }

    @Test
    void isResourceGranted_shouldReturnFalseWhenRpcThrows() throws Exception {
        AuthRpcApi authApiService = mock(AuthRpcApi.class);
        AuthContentAuthorizationInfraPort port = new AuthContentAuthorizationInfraPort();
        setField(port, "authApiService", authApiService);

        when(authApiService.resolveResourceAccess(any())).thenThrow(new RuntimeException("rpc down"));

        TestIo.input("userId", "user-1");
        TestIo.input("resourceId", "resource-1");
        boolean granted = port.isResourceGranted("user-1", "resource-1");
        TestIo.output("granted", granted);
        assertFalse(granted);
    }

    @Test
    void isResourceGranted_shouldReturnFalseWhenRpcReturnsNull() throws Exception {
        AuthRpcApi authApiService = mock(AuthRpcApi.class);
        AuthContentAuthorizationInfraPort port = new AuthContentAuthorizationInfraPort();
        setField(port, "authApiService", authApiService);

        when(authApiService.resolveResourceAccess(any())).thenReturn(null);

        TestIo.input("userId", "user-1");
        TestIo.input("resourceId", "resource-1");
        boolean granted = port.isResourceGranted("user-1", "resource-1");
        TestIo.output("granted", granted);
        assertFalse(granted);
    }

    @Test
    void ensureResourceGranted_shouldThrowWhenNotGranted() throws Exception {
        AuthRpcApi authApiService = mock(AuthRpcApi.class);
        AuthContentAuthorizationInfraPort port = new AuthContentAuthorizationInfraPort();
        setField(port, "authApiService", authApiService);

        ResourceAccessRpcApiResult notGrantedResult = new ResourceAccessRpcApiResult(false, false, false,
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of());
        when(authApiService.resolveResourceAccess(any())).thenReturn(notGrantedResult);

        TestIo.input("userId", "user-1");
        TestIo.input("resourceId", "resource-1");
        assertThrows(AccessDeniedException.class, () -> port.ensureResourceGranted("user-1", "resource-1"));
        TestIo.output("exceptionThrown", true);
    }

    // ---------------------------------------------------------------
    // Helper
    // ---------------------------------------------------------------

    private static void setField(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
