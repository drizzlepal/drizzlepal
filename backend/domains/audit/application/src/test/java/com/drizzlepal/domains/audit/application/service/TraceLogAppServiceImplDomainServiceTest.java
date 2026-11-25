package com.drizzlepal.domains.audit.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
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
import com.drizzlepal.domains.audit.application.dto.RegionIpStatAppDto;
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
 * TraceLogAppServiceImpl 测试：分页查询、详情、链路追踪、统计、地域统计、地域 IP 统计，含动作级权限校验。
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

    @Test
    void testRegionIpStatsAuthorized() {
        OperationAuditRecordRepositoryDomainRepository opRepo =
                mock(OperationAuditRecordRepositoryDomainRepository.class, RETURNS_DEEP_STUBS);
        AuthAuditRecordRepositoryDomainRepository auRepo =
                mock(AuthAuditRecordRepositoryDomainRepository.class, RETURNS_DEEP_STUBS);
        RuntimeLogRecordRepositoryDomainRepository rtRepo =
                mock(RuntimeLogRecordRepositoryDomainRepository.class, RETURNS_DEEP_STUBS);
        AuditAuthorizationAppPort authz = mock(AuditAuthorizationAppPort.class, RETURNS_DEEP_STUBS);

        TraceLogAppServiceImpl service =
                new TraceLogAppServiceImpl(opRepo, auRepo, rtRepo, authz);

        // 操作日志记录：同一 IP 出现 2 次操作
        OperationAuditRecordDomainValueObj op1 = new OperationAuditRecordDomainValueObj(
                "op-1", "trace-1", LocalDateTime.now(), "user-1", "user1", "admin", "login",
                "POST", "/api/auth/login", "digest", "SUCCESS", null, "192.168.1.10", "UA", "dev-1", 10);
        OperationAuditRecordDomainValueObj op2 = new OperationAuditRecordDomainValueObj(
                "op-2", "trace-2", LocalDateTime.now(), "user-2", "user2", "admin", "query",
                "GET", "/api/data", "digest", "SUCCESS", null, "192.168.1.10", "UA", "dev-2", 5);
        // 另一个 IP：1 次操作
        OperationAuditRecordDomainValueObj op3 = new OperationAuditRecordDomainValueObj(
                "op-3", "trace-3", LocalDateTime.now(), "user-3", "user3", "admin", "query",
                "GET", "/api/data", "digest", "FAIL", null, "10.0.0.5", "UA", "dev-3", 20);

        // 审计日志记录：192.168.1.10 再出现 1 次审计
        AuthAuditRecordDomainValueObj au1 = new AuthAuditRecordDomainValueObj(
                "au-1", "trace-4", LocalDateTime.now(), "LOGIN_SUCCESS", "id-1", "user-1", "user1",
                "session-1", "WEB", "dev-1", "192.168.1.10", "UA", null, "res-1", "granted", "detail");
        // 10.0.0.5 出现 1 次审计
        AuthAuditRecordDomainValueObj au2 = new AuthAuditRecordDomainValueObj(
                "au-2", "trace-5", LocalDateTime.now(), "LOGIN_SUCCESS", "id-2", "user-3", "user3",
                "session-2", "WEB", "dev-3", "10.0.0.5", "UA", null, "res-2", "granted", "detail");

        PageResult<OperationAuditRecordDomainValueObj> opPage =
                new PageResult<>(List.of(op1, op2, op3), 3L, 1, 20);
        PageResult<AuthAuditRecordDomainValueObj> auditPage =
                new PageResult<>(List.of(au1, au2), 2L, 1, 20);
        // 错误操作记录：192.168.1.10 有 1 条 FAIL（op3 是 FAIL）
        PageResult<OperationAuditRecordDomainValueObj> errorPage =
                new PageResult<>(List.of(op3), 1L, 1, 20);

        doNothing().when(authz).ensureResourceGranted(eq(USER_ID), eq(RESOURCE_STATS));
        // 根据查询参数返回不同结果
        lenient().when(opRepo.page(argThat(q -> q != null && (q.getResult() == null || !"FAIL".equals(q.getResult())))))
                .thenReturn(opPage);
        lenient().when(opRepo.page(argThat(q -> q != null && "FAIL".equals(q.getResult()))))
                .thenReturn(errorPage);
        lenient().when(auRepo.page(any(AuditQueryDomainValueObj.class)))
                .thenReturn(auditPage);

        TestIo.input("province", "广东省");
        TestIo.input("city", "广州市");
        TestIo.input("days", 7);
        TestIo.input("keyword", null);
        TestIo.input("page", 1);
        TestIo.input("size", 20);
        TestIo.input("userId", USER_ID);
        PageResult<RegionIpStatAppDto> result = service.regionIpStats("广东省", "广州市", 7, null, 1, 20, USER_ID);

        TestIo.output("total", result.getTotal());
        TestIo.output("records", result.getRecords().size());

        // 合并去重后：192.168.1.10 (op:2, audit:1, error:0), 10.0.0.5 (op:1, audit:1, error:1)
        assertEquals(2L, result.getTotal());
        assertEquals(2, result.getRecords().size());

        // 按总次数倒序：192.168.1.10 (3) > 10.0.0.5 (2)
        RegionIpStatAppDto first = result.getRecords().get(0);
        assertEquals("192.168.1.10", first.getIp());
        assertEquals(2L, first.getOperationCount());
        assertEquals(1L, first.getAuditCount());
        assertEquals(0L, first.getErrorCount());

        RegionIpStatAppDto second = result.getRecords().get(1);
        assertEquals("10.0.0.5", second.getIp());
        assertEquals(1L, second.getOperationCount());
        assertEquals(1L, second.getAuditCount());
        assertEquals(1L, second.getErrorCount());
    }

    @Test
    void testRegionIpStatsWithKeywordFilter() {
        OperationAuditRecordRepositoryDomainRepository opRepo =
                mock(OperationAuditRecordRepositoryDomainRepository.class, RETURNS_DEEP_STUBS);
        AuthAuditRecordRepositoryDomainRepository auRepo =
                mock(AuthAuditRecordRepositoryDomainRepository.class, RETURNS_DEEP_STUBS);
        RuntimeLogRecordRepositoryDomainRepository rtRepo =
                mock(RuntimeLogRecordRepositoryDomainRepository.class, RETURNS_DEEP_STUBS);
        AuditAuthorizationAppPort authz = mock(AuditAuthorizationAppPort.class, RETURNS_DEEP_STUBS);

        TraceLogAppServiceImpl service =
                new TraceLogAppServiceImpl(opRepo, auRepo, rtRepo, authz);

        OperationAuditRecordDomainValueObj op1 = new OperationAuditRecordDomainValueObj(
                "op-1", "trace-1", LocalDateTime.now(), "user-1", "user1", "admin", "login",
                "POST", "/api/auth/login", "digest", "SUCCESS", null, "192.168.1.10", "UA", "dev-1", 10);
        OperationAuditRecordDomainValueObj op2 = new OperationAuditRecordDomainValueObj(
                "op-2", "trace-2", LocalDateTime.now(), "user-2", "user2", "admin", "query",
                "GET", "/api/data", "digest", "SUCCESS", null, "10.0.0.5", "UA", "dev-2", 5);

        PageResult<OperationAuditRecordDomainValueObj> opPageAll =
                new PageResult<>(List.of(op1, op2), 2L, 1, 20);
        PageResult<OperationAuditRecordDomainValueObj> opPageFiltered =
                new PageResult<>(List.of(op1), 1L, 1, 20);
        PageResult<AuthAuditRecordDomainValueObj> auditPage =
                new PageResult<>(List.of(), 0L, 1, 20);
        PageResult<OperationAuditRecordDomainValueObj> errorPage =
                new PageResult<>(List.of(), 0L, 1, 20);

        doNothing().when(authz).ensureResourceGranted(eq(USER_ID), eq(RESOURCE_STATS));
        // 无 keyword 时返回全部
        lenient().when(opRepo.page(argThat(q -> q != null && (q.getResult() == null || !"FAIL".equals(q.getResult())) && (q.getKeyword() == null || q.getKeyword().isEmpty()))))
                .thenReturn(opPageAll);
        // 有 keyword "192.168" 时只返回匹配的
        lenient().when(opRepo.page(argThat(q -> q != null && (q.getResult() == null || !"FAIL".equals(q.getResult())) && "192.168".equals(q.getKeyword()))))
                .thenReturn(opPageFiltered);
        lenient().when(opRepo.page(argThat(q -> q != null && "FAIL".equals(q.getResult()))))
                .thenReturn(errorPage);
        lenient().when(auRepo.page(any(AuditQueryDomainValueObj.class)))
                .thenReturn(auditPage);

        TestIo.input("province", "广东省");
        TestIo.input("city", null);
        TestIo.input("days", 7);
        TestIo.input("keyword", "192.168");
        TestIo.input("page", 1);
        TestIo.input("size", 20);
        TestIo.input("userId", USER_ID);
        PageResult<RegionIpStatAppDto> result = service.regionIpStats("广东省", null, 7, "192.168", 1, 20, USER_ID);

        TestIo.output("total", result.getTotal());
        // keyword "192.168" 应匹配 192.168.1.10
        assertEquals(1L, result.getTotal());
        assertEquals("192.168.1.10", result.getRecords().get(0).getIp());
    }

    @Test
    void testRegionIpStatsAccessDenied() {
        OperationAuditRecordRepositoryDomainRepository opRepo =
                mock(OperationAuditRecordRepositoryDomainRepository.class, RETURNS_DEEP_STUBS);
        AuthAuditRecordRepositoryDomainRepository auRepo =
                mock(AuthAuditRecordRepositoryDomainRepository.class, RETURNS_DEEP_STUBS);
        RuntimeLogRecordRepositoryDomainRepository rtRepo =
                mock(RuntimeLogRecordRepositoryDomainRepository.class, RETURNS_DEEP_STUBS);
        AuditAuthorizationAppPort authz = mock(AuditAuthorizationAppPort.class, RETURNS_DEEP_STUBS);

        TraceLogAppServiceImpl service =
                new TraceLogAppServiceImpl(opRepo, auRepo, rtRepo, authz);

        doThrow(new AccessDeniedException("无权限")).when(authz)
                .ensureResourceGranted(eq(USER_ID), eq(RESOURCE_STATS));

        TestIo.input("province", "广东省");
        TestIo.input("userId", USER_ID);
        TestIo.output("exception", AccessDeniedException.class.getSimpleName());
        assertThrows(AccessDeniedException.class,
                () -> service.regionIpStats("广东省", "广州市", 7, null, 1, 20, USER_ID));
    }

    @Test
    void testRegionIpStatsEmptyResult() {
        OperationAuditRecordRepositoryDomainRepository opRepo =
                mock(OperationAuditRecordRepositoryDomainRepository.class, RETURNS_DEEP_STUBS);
        AuthAuditRecordRepositoryDomainRepository auRepo =
                mock(AuthAuditRecordRepositoryDomainRepository.class, RETURNS_DEEP_STUBS);
        RuntimeLogRecordRepositoryDomainRepository rtRepo =
                mock(RuntimeLogRecordRepositoryDomainRepository.class, RETURNS_DEEP_STUBS);
        AuditAuthorizationAppPort authz = mock(AuditAuthorizationAppPort.class, RETURNS_DEEP_STUBS);

        TraceLogAppServiceImpl service =
                new TraceLogAppServiceImpl(opRepo, auRepo, rtRepo, authz);

        PageResult<OperationAuditRecordDomainValueObj> opPage =
                new PageResult<>(List.of(), 0L, 1, 20);
        PageResult<AuthAuditRecordDomainValueObj> auditPage =
                new PageResult<>(List.of(), 0L, 1, 20);
        PageResult<OperationAuditRecordDomainValueObj> errorPage =
                new PageResult<>(List.of(), 0L, 1, 20);

        doNothing().when(authz).ensureResourceGranted(eq(USER_ID), eq(RESOURCE_STATS));
        lenient().when(opRepo.page(argThat(q -> q != null && (q.getResult() == null || !"FAIL".equals(q.getResult())))))
                .thenReturn(opPage);
        lenient().when(opRepo.page(argThat(q -> q != null && "FAIL".equals(q.getResult()))))
                .thenReturn(errorPage);
        lenient().when(auRepo.page(any(AuditQueryDomainValueObj.class)))
                .thenReturn(auditPage);

        TestIo.input("province", "西藏自治区");
        TestIo.input("city", null);
        TestIo.input("days", 7);
        TestIo.input("keyword", null);
        TestIo.input("page", 1);
        TestIo.input("size", 20);
        TestIo.input("userId", USER_ID);
        PageResult<RegionIpStatAppDto> result = service.regionIpStats("西藏自治区", null, 7, null, 1, 20, USER_ID);

        TestIo.output("total", result.getTotal());
        assertEquals(0L, result.getTotal());
        assertEquals(0, result.getRecords().size());
    }

    @Test
    void testRegionIpStatsNullIpAndNullOccurredAt() {
        OperationAuditRecordRepositoryDomainRepository opRepo =
                mock(OperationAuditRecordRepositoryDomainRepository.class, RETURNS_DEEP_STUBS);
        AuthAuditRecordRepositoryDomainRepository auRepo =
                mock(AuthAuditRecordRepositoryDomainRepository.class, RETURNS_DEEP_STUBS);
        RuntimeLogRecordRepositoryDomainRepository rtRepo =
                mock(RuntimeLogRecordRepositoryDomainRepository.class, RETURNS_DEEP_STUBS);
        AuditAuthorizationAppPort authz = mock(AuditAuthorizationAppPort.class, RETURNS_DEEP_STUBS);

        TraceLogAppServiceImpl service =
                new TraceLogAppServiceImpl(opRepo, auRepo, rtRepo, authz);

        // 操作日志：一条 IP 为空（continue），一条 IP 正常但 occurredAt 为空（三元 false 分支）
        OperationAuditRecordDomainValueObj opNullIp = new OperationAuditRecordDomainValueObj(
                "op-null-ip", "trace-1", null, "user-1", "user1", "admin", "login",
                "POST", "/api/x", "digest", "SUCCESS", null, null, "UA", "dev-1", 1);
        OperationAuditRecordDomainValueObj opNullTime = new OperationAuditRecordDomainValueObj(
                "op-null-time", "trace-2", null, "user-2", "user2", "admin", "query",
                "GET", "/api/y", "digest", "SUCCESS", null, "1.1.1.1", "UA", "dev-2", 1);
        // 审计日志：一条 IP 为空，一条 IP 正常但 occurredAt 为空
        AuthAuditRecordDomainValueObj auNullIp = new AuthAuditRecordDomainValueObj(
                "au-null-ip", "trace-3", null, "LOGIN_SUCCESS", "id-1", "user-1", "user1",
                "session-1", "WEB", "dev-1", null, "UA", null, "res-1", "granted", "detail");
        AuthAuditRecordDomainValueObj auNullTime = new AuthAuditRecordDomainValueObj(
                "au-null-time", "trace-4", null, "LOGIN_SUCCESS", "id-2", "user-2", "user2",
                "session-2", "WEB", "dev-2", "2.2.2.2", "UA", null, "res-2", "granted", "detail");
        // 错误日志：一条 IP 为空，一条 IP 正常但 occurredAt 为空
        OperationAuditRecordDomainValueObj errNullIp = new OperationAuditRecordDomainValueObj(
                "err-null-ip", "trace-5", null, "user-3", "user3", "admin", "query",
                "GET", "/api/z", "digest", "FAIL", null, null, "UA", "dev-3", 1);
        OperationAuditRecordDomainValueObj errNullTime = new OperationAuditRecordDomainValueObj(
                "err-null-time", "trace-6", null, "user-4", "user4", "admin", "query",
                "GET", "/api/w", "digest", "FAIL", null, "3.3.3.3", "UA", "dev-4", 1);

        PageResult<OperationAuditRecordDomainValueObj> opPage =
                new PageResult<>(List.of(opNullIp, opNullTime), 2L, 1, 20);
        PageResult<AuthAuditRecordDomainValueObj> auditPage =
                new PageResult<>(List.of(auNullIp, auNullTime), 2L, 1, 20);
        PageResult<OperationAuditRecordDomainValueObj> errorPage =
                new PageResult<>(List.of(errNullIp, errNullTime), 2L, 1, 20);

        doNothing().when(authz).ensureResourceGranted(eq(USER_ID), eq(RESOURCE_STATS));
        lenient().when(opRepo.page(argThat(q -> q != null && (q.getResult() == null || !"FAIL".equals(q.getResult())))))
                .thenReturn(opPage);
        lenient().when(opRepo.page(argThat(q -> q != null && "FAIL".equals(q.getResult()))))
                .thenReturn(errorPage);
        lenient().when(auRepo.page(any(AuditQueryDomainValueObj.class))).thenReturn(auditPage);

        TestIo.input("province", "广东省");
        TestIo.input("city", "广州市");
        PageResult<RegionIpStatAppDto> result = service.regionIpStats("广东省", "广州市", 7, null, 1, 20, USER_ID);

        TestIo.output("total", result.getTotal());
        // 仅 3 个非空 IP 计入：1.1.1.1 / 2.2.2.2 / 3.3.3.3
        assertEquals(3L, result.getTotal());
        assertEquals(3, result.getRecords().size());
    }
}
