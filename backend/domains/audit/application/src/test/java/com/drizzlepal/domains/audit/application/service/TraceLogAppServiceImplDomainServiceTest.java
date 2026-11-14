package com.drizzlepal.domains.audit.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.audit.application.dto.AuditStatsAppDto;
import com.drizzlepal.domains.audit.application.dto.AuditTraceEntryAppDto;
import com.drizzlepal.domains.audit.application.dto.AuditTraceViewAppDto;
import com.drizzlepal.domains.audit.application.dto.RegionStatAppDto;
import com.drizzlepal.domains.audit.application.exception.EntityNotFoundAppException;
import com.drizzlepal.domains.audit.application.port.AuditAuthorizationAppPort;
import com.drizzlepal.domains.audit.domain.model.valueobject.AuthAuditEventTypeDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.AuthAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.AuditQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationAuditIdDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationLogQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RegionStatDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.repository.AuthAuditRecordRepositoryDomainRepository;
import com.drizzlepal.domains.audit.domain.repository.OperationAuditRecordRepositoryDomainRepository;
import com.drizzlepal.domains.audit.domain.repository.RuntimeLogRecordRepositoryDomainRepository;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.service.DomainService;

/**
 * TraceLogAppServiceImpl 测试：分页查询、详情、链路追踪、统计、地域统计，含动作级权限校验。
 */
@ExtendWith(MockitoExtension.class)
class TraceLogAppServiceImplDomainServiceTest implements DomainService {

    private static final String USER_ID = "admin-1";
    private static final String RESOURCE_PAGE = "api.admin.logs.operations.page";
    private static final String RESOURCE_DETAIL = "api.admin.logs.operations.detail";
    private static final String RESOURCE_LOGINS = "api.admin.logs.logins.page";
    private static final String RESOURCE_RUNTIME = "api.admin.logs.runtime.page";
    private static final String RESOURCE_TRACE = "api.admin.logs.trace";
    private static final String RESOURCE_STATS = "api.admin.logs.stats";

    @Test
    void testPageOperationsAuthorized() {
        OperationAuditRecordRepositoryDomainRepository opRepo =
                mock(OperationAuditRecordRepositoryDomainRepository.class);
        AuthAuditRecordRepositoryDomainRepository auRepo =
                mock(AuthAuditRecordRepositoryDomainRepository.class);
        RuntimeLogRecordRepositoryDomainRepository rtRepo =
                mock(RuntimeLogRecordRepositoryDomainRepository.class);
        AuditAuthorizationAppPort authz = mock(AuditAuthorizationAppPort.class);

        TraceLogAppServiceImpl service =
                new TraceLogAppServiceImpl(opRepo, auRepo, rtRepo, authz);

        OperationLogQueryDomainValueObj query =
                new OperationLogQueryDomainValueObj(1, 20, null, null, null, null, null, null, null, null);
        PageResult<OperationAuditRecordDomainValueObj> expected =
                new PageResult<>(List.of(), 0L, 1, 20);
        when(opRepo.page(query)).thenReturn(expected);
        doNothing().when(authz).ensureResourceGranted(eq(USER_ID), eq(RESOURCE_PAGE));

        TestIo.input("userId", USER_ID);
        TestIo.input("resource", RESOURCE_PAGE);
        PageResult<OperationAuditRecordDomainValueObj> result =
                service.pageOperations(query, USER_ID);
        TestIo.output("total", result.getTotal());
        assertEquals(0L, result.getTotal());
    }

    @Test
    void testPageOperationsAccessDenied() {
        OperationAuditRecordRepositoryDomainRepository opRepo =
                mock(OperationAuditRecordRepositoryDomainRepository.class);
        AuthAuditRecordRepositoryDomainRepository auRepo =
                mock(AuthAuditRecordRepositoryDomainRepository.class);
        RuntimeLogRecordRepositoryDomainRepository rtRepo =
                mock(RuntimeLogRecordRepositoryDomainRepository.class);
        AuditAuthorizationAppPort authz = mock(AuditAuthorizationAppPort.class);

        TraceLogAppServiceImpl service =
                new TraceLogAppServiceImpl(opRepo, auRepo, rtRepo, authz);

        OperationLogQueryDomainValueObj query =
                new OperationLogQueryDomainValueObj(1, 20, null, null, null, null, null, null, null, null);
        doThrow(new AccessDeniedException("无权限")).when(authz)
                .ensureResourceGranted(eq(USER_ID), eq(RESOURCE_PAGE));

        TestIo.input("userId", USER_ID);
        TestIo.output("exception", AccessDeniedException.class.getSimpleName());
        assertThrows(AccessDeniedException.class,
                () -> service.pageOperations(query, USER_ID));
    }

    @Test
    void testOperationDetailFound() {
        OperationAuditRecordRepositoryDomainRepository opRepo =
                mock(OperationAuditRecordRepositoryDomainRepository.class);
        AuthAuditRecordRepositoryDomainRepository auRepo =
                mock(AuthAuditRecordRepositoryDomainRepository.class);
        RuntimeLogRecordRepositoryDomainRepository rtRepo =
                mock(RuntimeLogRecordRepositoryDomainRepository.class);
        AuditAuthorizationAppPort authz = mock(AuditAuthorizationAppPort.class);

        TraceLogAppServiceImpl service =
                new TraceLogAppServiceImpl(opRepo, auRepo, rtRepo, authz);

        OperationAuditRecordDomainValueObj record = new OperationAuditRecordDomainValueObj(
                "id-1", "trace-1", LocalDateTime.now(), "user-1", "user1", "admin", "create",
                "POST", "/api/admin/users", "digest", "SUCCESS", null, "127.0.0.1", "UA", "device-1", 10);
        doNothing().when(authz).ensureResourceGranted(eq(USER_ID), eq(RESOURCE_DETAIL));
        when(opRepo.findById(new OperationAuditIdDomainValueObj("id-1")))
                .thenReturn(java.util.Optional.of(record));

        TestIo.input("id", "id-1");
        TestIo.input("userId", USER_ID);
        OperationAuditRecordDomainValueObj result = service.operationDetail("id-1", USER_ID);
        TestIo.output("foundId", result.getId());
        assertEquals("id-1", result.getId());
    }

    @Test
    void testOperationDetailNotFound() {
        OperationAuditRecordRepositoryDomainRepository opRepo =
                mock(OperationAuditRecordRepositoryDomainRepository.class);
        AuthAuditRecordRepositoryDomainRepository auRepo =
                mock(AuthAuditRecordRepositoryDomainRepository.class);
        RuntimeLogRecordRepositoryDomainRepository rtRepo =
                mock(RuntimeLogRecordRepositoryDomainRepository.class);
        AuditAuthorizationAppPort authz = mock(AuditAuthorizationAppPort.class);

        TraceLogAppServiceImpl service =
                new TraceLogAppServiceImpl(opRepo, auRepo, rtRepo, authz);

        doNothing().when(authz).ensureResourceGranted(eq(USER_ID), eq(RESOURCE_DETAIL));
        when(opRepo.findById(new OperationAuditIdDomainValueObj("missing")))
                .thenReturn(java.util.Optional.empty());

        TestIo.input("id", "missing");
        TestIo.output("exception", EntityNotFoundAppException.class.getSimpleName());
        assertThrows(EntityNotFoundAppException.class, () -> service.operationDetail("missing", USER_ID));
    }

    @Test
    void testOperationDetailAccessDenied() {
        OperationAuditRecordRepositoryDomainRepository opRepo =
                mock(OperationAuditRecordRepositoryDomainRepository.class);
        AuthAuditRecordRepositoryDomainRepository auRepo =
                mock(AuthAuditRecordRepositoryDomainRepository.class);
        RuntimeLogRecordRepositoryDomainRepository rtRepo =
                mock(RuntimeLogRecordRepositoryDomainRepository.class);
        AuditAuthorizationAppPort authz = mock(AuditAuthorizationAppPort.class);

        TraceLogAppServiceImpl service =
                new TraceLogAppServiceImpl(opRepo, auRepo, rtRepo, authz);

        doThrow(new AccessDeniedException("无权限")).when(authz)
                .ensureResourceGranted(eq(USER_ID), eq(RESOURCE_DETAIL));

        TestIo.input("id", "id-1");
        TestIo.output("exception", AccessDeniedException.class.getSimpleName());
        assertThrows(AccessDeniedException.class, () -> service.operationDetail("id-1", USER_ID));
    }

    @Test
    void testPageAuthAuditsAuthorized() {
        OperationAuditRecordRepositoryDomainRepository opRepo =
                mock(OperationAuditRecordRepositoryDomainRepository.class);
        AuthAuditRecordRepositoryDomainRepository auRepo =
                mock(AuthAuditRecordRepositoryDomainRepository.class);
        RuntimeLogRecordRepositoryDomainRepository rtRepo =
                mock(RuntimeLogRecordRepositoryDomainRepository.class);
        AuditAuthorizationAppPort authz = mock(AuditAuthorizationAppPort.class);

        TraceLogAppServiceImpl service =
                new TraceLogAppServiceImpl(opRepo, auRepo, rtRepo, authz);

        AuditQueryDomainValueObj query =
                new AuditQueryDomainValueObj(1, 20, null, null, null, null, null, null, null);
        PageResult<AuthAuditRecordDomainValueObj> expected =
                new PageResult<>(List.of(), 0L, 1, 20);
        when(auRepo.page(query)).thenReturn(expected);
        doNothing().when(authz).ensureResourceGranted(eq(USER_ID), eq(RESOURCE_LOGINS));

        TestIo.input("userId", USER_ID);
        TestIo.input("resource", RESOURCE_LOGINS);
        PageResult<AuthAuditRecordDomainValueObj> result = service.pageAuthAudits(query, USER_ID);
        TestIo.output("total", result.getTotal());
        assertEquals(0L, result.getTotal());
    }

    @Test
    void testPageAuthAuditsAccessDenied() {
        OperationAuditRecordRepositoryDomainRepository opRepo =
                mock(OperationAuditRecordRepositoryDomainRepository.class);
        AuthAuditRecordRepositoryDomainRepository auRepo =
                mock(AuthAuditRecordRepositoryDomainRepository.class);
        RuntimeLogRecordRepositoryDomainRepository rtRepo =
                mock(RuntimeLogRecordRepositoryDomainRepository.class);
        AuditAuthorizationAppPort authz = mock(AuditAuthorizationAppPort.class);

        TraceLogAppServiceImpl service =
                new TraceLogAppServiceImpl(opRepo, auRepo, rtRepo, authz);

        AuditQueryDomainValueObj query =
                new AuditQueryDomainValueObj(1, 20, null, null, null, null, null, null, null);
        doThrow(new AccessDeniedException("无权限")).when(authz)
                .ensureResourceGranted(eq(USER_ID), eq(RESOURCE_LOGINS));

        TestIo.input("userId", USER_ID);
        TestIo.output("exception", AccessDeniedException.class.getSimpleName());
        assertThrows(AccessDeniedException.class, () -> service.pageAuthAudits(query, USER_ID));
    }

    @Test
    void testPageRuntimeAuthorized() {
        OperationAuditRecordRepositoryDomainRepository opRepo =
                mock(OperationAuditRecordRepositoryDomainRepository.class);
        AuthAuditRecordRepositoryDomainRepository auRepo =
                mock(AuthAuditRecordRepositoryDomainRepository.class);
        RuntimeLogRecordRepositoryDomainRepository rtRepo =
                mock(RuntimeLogRecordRepositoryDomainRepository.class);
        AuditAuthorizationAppPort authz = mock(AuditAuthorizationAppPort.class);

        TraceLogAppServiceImpl service =
                new TraceLogAppServiceImpl(opRepo, auRepo, rtRepo, authz);

        RuntimeLogQueryDomainValueObj query =
                new RuntimeLogQueryDomainValueObj(1, 20, null, null, null, null, null, null, null);
        PageResult<RuntimeLogRecordDomainValueObj> expected =
                new PageResult<>(List.of(), 0L, 1, 20);
        when(rtRepo.page(query)).thenReturn(expected);
        doNothing().when(authz).ensureResourceGranted(eq(USER_ID), eq(RESOURCE_RUNTIME));

        TestIo.input("userId", USER_ID);
        TestIo.input("resource", RESOURCE_RUNTIME);
        PageResult<RuntimeLogRecordDomainValueObj> result = service.pageRuntime(query, USER_ID);
        TestIo.output("total", result.getTotal());
        assertEquals(0L, result.getTotal());
    }

    @Test
    void testPageRuntimeAccessDenied() {
        OperationAuditRecordRepositoryDomainRepository opRepo =
                mock(OperationAuditRecordRepositoryDomainRepository.class);
        AuthAuditRecordRepositoryDomainRepository auRepo =
                mock(AuthAuditRecordRepositoryDomainRepository.class);
        RuntimeLogRecordRepositoryDomainRepository rtRepo =
                mock(RuntimeLogRecordRepositoryDomainRepository.class);
        AuditAuthorizationAppPort authz = mock(AuditAuthorizationAppPort.class);

        TraceLogAppServiceImpl service =
                new TraceLogAppServiceImpl(opRepo, auRepo, rtRepo, authz);

        RuntimeLogQueryDomainValueObj query =
                new RuntimeLogQueryDomainValueObj(1, 20, null, null, null, null, null, null, null);
        doThrow(new AccessDeniedException("无权限")).when(authz)
                .ensureResourceGranted(eq(USER_ID), eq(RESOURCE_RUNTIME));

        TestIo.input("userId", USER_ID);
        TestIo.output("exception", AccessDeniedException.class.getSimpleName());
        assertThrows(AccessDeniedException.class, () -> service.pageRuntime(query, USER_ID));
    }

    @Test
    void testTraceWithEntries() {
        OperationAuditRecordRepositoryDomainRepository opRepo =
                mock(OperationAuditRecordRepositoryDomainRepository.class);
        AuthAuditRecordRepositoryDomainRepository auRepo =
                mock(AuthAuditRecordRepositoryDomainRepository.class);
        RuntimeLogRecordRepositoryDomainRepository rtRepo =
                mock(RuntimeLogRecordRepositoryDomainRepository.class);
        AuditAuthorizationAppPort authz = mock(AuditAuthorizationAppPort.class);

        TraceLogAppServiceImpl service =
                new TraceLogAppServiceImpl(opRepo, auRepo, rtRepo, authz);

        OperationAuditRecordDomainValueObj opRecord = new OperationAuditRecordDomainValueObj(
                "op-1", "trace-x", LocalDateTime.now(), "user-1", "user1", "admin", "create",
                "POST", "/api/admin/users", "digest", "SUCCESS", null, "127.0.0.1", "UA", "device-1", 10);
        AuthAuditRecordDomainValueObj auRecord = new AuthAuditRecordDomainValueObj(
                "au-1", "trace-x", LocalDateTime.now(), "LOGIN_SUCCESS", "identifier-1",
                "user-1", "user1", "session-1", "WEB", "device-1", "127.0.0.1", "UA",
                null, "resource-1", "granted", "detail");
        RuntimeLogRecordDomainValueObj rtRecord = new RuntimeLogRecordDomainValueObj(
                1L, LocalDateTime.now(), "ERROR", "trace-x", "auth", "logger", "thread",
                "error message", "exception", "device-1");

        doNothing().when(authz).ensureResourceGranted(eq(USER_ID), eq(RESOURCE_TRACE));
        when(opRepo.findByTraceId(eq("trace-x"), any(), any())).thenReturn(List.of(opRecord));
        when(auRepo.findByTraceId(eq("trace-x"), any(), any())).thenReturn(List.of(auRecord));
        when(rtRepo.findByTraceId(eq("trace-x"), any(), any())).thenReturn(List.of(rtRecord));

        TestIo.input("traceId", "trace-x");
        TestIo.input("userId", USER_ID);
        AuditTraceViewAppDto result = service.trace("trace-x", USER_ID);
        TestIo.output("entryCount", result.getEntries().size());
        assertNotNull(result);
        assertEquals("trace-x", result.getTraceId());
        assertTrue(result.getEntries().size() >= 3);
    }

    @Test
    void testTraceEmpty() {
        OperationAuditRecordRepositoryDomainRepository opRepo =
                mock(OperationAuditRecordRepositoryDomainRepository.class);
        AuthAuditRecordRepositoryDomainRepository auRepo =
                mock(AuthAuditRecordRepositoryDomainRepository.class);
        RuntimeLogRecordRepositoryDomainRepository rtRepo =
                mock(RuntimeLogRecordRepositoryDomainRepository.class);
        AuditAuthorizationAppPort authz = mock(AuditAuthorizationAppPort.class);

        TraceLogAppServiceImpl service =
                new TraceLogAppServiceImpl(opRepo, auRepo, rtRepo, authz);

        doNothing().when(authz).ensureResourceGranted(eq(USER_ID), eq(RESOURCE_TRACE));
        when(opRepo.findByTraceId(any(), any(), any())).thenReturn(List.of());
        when(auRepo.findByTraceId(any(), any(), any())).thenReturn(List.of());
        when(rtRepo.findByTraceId(any(), any(), any())).thenReturn(List.of());

        TestIo.input("traceId", "empty-trace");
        TestIo.input("userId", USER_ID);
        AuditTraceViewAppDto result = service.trace("empty-trace", USER_ID);
        TestIo.output("entryCount", result.getEntries().size());
        assertNotNull(result);
        assertEquals(0, result.getEntries().size());
    }

    @Test
    void testStats() {
        OperationAuditRecordRepositoryDomainRepository opRepo =
                mock(OperationAuditRecordRepositoryDomainRepository.class);
        AuthAuditRecordRepositoryDomainRepository auRepo =
                mock(AuthAuditRecordRepositoryDomainRepository.class);
        RuntimeLogRecordRepositoryDomainRepository rtRepo =
                mock(RuntimeLogRecordRepositoryDomainRepository.class);
        AuditAuthorizationAppPort authz = mock(AuditAuthorizationAppPort.class);

        TraceLogAppServiceImpl service =
                new TraceLogAppServiceImpl(opRepo, auRepo, rtRepo, authz);

        Map<String, Long> operationCounts = Map.of("SUCCESS", 10L, "FAIL", 2L);
        Map<String, Long> authCounts = Map.of(
                AuthAuditEventTypeDomainValueObj.LOGIN_SUCCESS, 5L,
                AuthAuditEventTypeDomainValueObj.LOGIN_FAIL, 2L,
                AuthAuditEventTypeDomainValueObj.LOGIN_LOCKED, 1L,
                AuthAuditEventTypeDomainValueObj.PERMISSION_GRANTED, 3L);

        doNothing().when(authz).ensureResourceGranted(eq(USER_ID), eq(RESOURCE_STATS));
        when(opRepo.countByResultSince(any())).thenReturn(operationCounts);
        when(auRepo.countByEventSince(any())).thenReturn(authCounts);
        when(rtRepo.countErrorSince(any())).thenReturn(7L);

        TestIo.input("userId", USER_ID);
        TestIo.input("resource", RESOURCE_STATS);
        AuditStatsAppDto result = service.stats(USER_ID);
        TestIo.output("operationTotal", result.getOperationTotal());
        TestIo.output("auditSuccess", result.getAuditSuccessCount());
        TestIo.output("auditFail", result.getAuditFailCount());
        TestIo.output("runtimeError", result.getRuntimeErrorCount());
        assertEquals(12L, result.getOperationTotal());
        assertEquals(5L, result.getAuditSuccessCount());
        // LOGIN_FAIL(2) + LOGIN_LOCKED(1) = 3
        assertEquals(3L, result.getAuditFailCount());
        assertEquals(7L, result.getRuntimeErrorCount());
    }

    @Test
    void testRegionStats() {
        OperationAuditRecordRepositoryDomainRepository opRepo =
                mock(OperationAuditRecordRepositoryDomainRepository.class);
        AuthAuditRecordRepositoryDomainRepository auRepo =
                mock(AuthAuditRecordRepositoryDomainRepository.class);
        RuntimeLogRecordRepositoryDomainRepository rtRepo =
                mock(RuntimeLogRecordRepositoryDomainRepository.class);
        AuditAuthorizationAppPort authz = mock(AuditAuthorizationAppPort.class);

        TraceLogAppServiceImpl service =
                new TraceLogAppServiceImpl(opRepo, auRepo, rtRepo, authz);

        RegionStatDomainValueObj opRow = new RegionStatDomainValueObj("广东省", "广州市", 10L, 0L, 5L, 2L);
        RegionStatDomainValueObj auRow = new RegionStatDomainValueObj("广东省", "广州市", 0L, 3L, 0L, 0L);
        RegionStatDomainValueObj opRow2 = new RegionStatDomainValueObj("浙江省", "杭州市", 5L, 0L, 3L, 1L);

        doNothing().when(authz).ensureResourceGranted(eq(USER_ID), eq(RESOURCE_STATS));
        when(opRepo.regionStatsSince(any())).thenReturn(List.of(opRow, opRow2));
        when(auRepo.regionStatsSince(any())).thenReturn(List.of(auRow));

        TestIo.input("days", 7);
        TestIo.input("userId", USER_ID);
        List<RegionStatAppDto> result = service.regionStats(7, USER_ID);
        TestIo.output("regionCount", result.size());
        assertEquals(2, result.size());
        // 广东省：operation 10 + audit 3，排序第一
        assertEquals("广东省", result.get(0).getProvince());
        assertEquals(10L, result.get(0).getOperationCount());
        assertEquals(3L, result.get(0).getAuditCount());
    }

    @Test
    void testRegionStatsAccessDenied() {
        OperationAuditRecordRepositoryDomainRepository opRepo =
                mock(OperationAuditRecordRepositoryDomainRepository.class);
        AuthAuditRecordRepositoryDomainRepository auRepo =
                mock(AuthAuditRecordRepositoryDomainRepository.class);
        RuntimeLogRecordRepositoryDomainRepository rtRepo =
                mock(RuntimeLogRecordRepositoryDomainRepository.class);
        AuditAuthorizationAppPort authz = mock(AuditAuthorizationAppPort.class);

        TraceLogAppServiceImpl service =
                new TraceLogAppServiceImpl(opRepo, auRepo, rtRepo, authz);

        doThrow(new AccessDeniedException("无权限")).when(authz)
                .ensureResourceGranted(eq(USER_ID), eq(RESOURCE_STATS));

        TestIo.input("days", 7);
        TestIo.output("exception", AccessDeniedException.class.getSimpleName());
        assertThrows(AccessDeniedException.class, () -> service.regionStats(7, USER_ID));
    }

    @Test
    void testTraceCoversPrivateMethodBranches() {
        OperationAuditRecordRepositoryDomainRepository opRepo =
                mock(OperationAuditRecordRepositoryDomainRepository.class);
        AuthAuditRecordRepositoryDomainRepository auRepo =
                mock(AuthAuditRecordRepositoryDomainRepository.class);
        RuntimeLogRecordRepositoryDomainRepository rtRepo =
                mock(RuntimeLogRecordRepositoryDomainRepository.class);
        AuditAuthorizationAppPort authz = mock(AuditAuthorizationAppPort.class);

        TraceLogAppServiceImpl service =
                new TraceLogAppServiceImpl(opRepo, auRepo, rtRepo, authz);

        // 操作审计：module/action 为 null，userId 为 null —— 覆盖 moduleAction 与 describeOperation 的 null 分支
        OperationAuditRecordDomainValueObj opRecord = new OperationAuditRecordDomainValueObj(
                "op-null", "trace-y", LocalDateTime.now(), null, null, null, null,
                null, null, null, null, null, null, null, null, 0);
        // 认证审计：未知 eventType，identifier/userId/clientIp 均为 null —— 覆盖 describeEvent default 与 describeAuthAudit 全空
        AuthAuditRecordDomainValueObj auRecord = new AuthAuditRecordDomainValueObj(
                "au-null", "trace-y", LocalDateTime.now(), "UNKNOWN_EVENT", null, null, null,
                null, null, null, null, null, null, null, null, null);
        // 运行日志：全部字段正常
        RuntimeLogRecordDomainValueObj rtRecord = new RuntimeLogRecordDomainValueObj(
                2L, LocalDateTime.now(), "INFO", "trace-y", "svc", "logger", "thread",
                "msg", null, "device");

        doNothing().when(authz).ensureResourceGranted(eq(USER_ID), eq(RESOURCE_TRACE));
        when(opRepo.findByTraceId(eq("trace-y"), any(), any())).thenReturn(List.of(opRecord));
        when(auRepo.findByTraceId(eq("trace-y"), any(), any())).thenReturn(List.of(auRecord));
        when(rtRepo.findByTraceId(eq("trace-y"), any(), any())).thenReturn(List.of(rtRecord));

        TestIo.input("traceId", "trace-y");
        TestIo.input("userId", USER_ID);
        AuditTraceViewAppDto result = service.trace("trace-y", USER_ID);
        TestIo.output("entryCount", result.getEntries().size());
        assertNotNull(result);
        assertEquals("trace-y", result.getTraceId());
        assertEquals(3, result.getEntries().size());
    }
}
