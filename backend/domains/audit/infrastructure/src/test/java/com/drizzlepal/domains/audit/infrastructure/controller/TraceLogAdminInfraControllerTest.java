package com.drizzlepal.domains.audit.infrastructure.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.audit.application.dto.AuditStatsAppDto;
import com.drizzlepal.domains.audit.application.dto.AuditTraceViewAppDto;
import com.drizzlepal.domains.audit.application.dto.RegionIpStatAppDto;
import com.drizzlepal.domains.audit.application.dto.RegionStatAppDto;
import com.drizzlepal.domains.audit.application.service.TraceLogAppService;
import com.drizzlepal.domains.audit.domain.model.valueobject.AuditQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationLogQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogRecordDomainValueObj;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.commons.test.TestIo;

/** 审计日志管理控制器纯 Java 单测（不依赖 Spring 上下文，直接实例化并调用方法）。 */
class TraceLogAdminInfraControllerTest {

    private TraceLogAppService traceLogAppService = mock(TraceLogAppService.class);
    private TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
    private TraceLogAdminInfraController controller =
            new TraceLogAdminInfraController(traceLogAppService, tokenContextProvider);

    @Test
    void operations_shouldReturnOk() {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(traceLogAppService.pageOperations(any(OperationLogQueryDomainValueObj.class), anyString()))
                .thenReturn(new PageResult<>(List.of(), 0L, 1, 20));

        TestIo.input("action", "operations");
        var result = controller.operations(1, 20, null, null, null, null, null, null, null, null);
        TestIo.output("status", result.getStatusCode().value());

        assertEquals(200, result.getStatusCode().value());
    }

    @Test
    void operationDetail_shouldReturnOk() {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(traceLogAppService.operationDetail(anyString(), anyString()))
                .thenReturn(mock(OperationAuditRecordDomainValueObj.class));

        TestIo.input("action", "operationDetail");
        var result = controller.operationDetail("op-1");
        TestIo.output("status", result.getStatusCode().value());

        assertEquals(200, result.getStatusCode().value());
    }

    @Test
    void logins_shouldReturnOk() {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(traceLogAppService.pageAuthAudits(any(AuditQueryDomainValueObj.class), anyString()))
                .thenReturn(new PageResult<>(List.of(), 0L, 1, 20));

        TestIo.input("action", "logins");
        var result = controller.logins(1, 20, null, null, null, null, null, null, null);
        TestIo.output("status", result.getStatusCode().value());

        assertEquals(200, result.getStatusCode().value());
    }

    @Test
    void runtime_shouldReturnOk() {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(traceLogAppService.pageRuntime(any(RuntimeLogQueryDomainValueObj.class), anyString()))
                .thenReturn(new PageResult<>(List.of(), 0L, 1, 20));

        TestIo.input("action", "runtime");
        var result = controller.runtime(1, 20, null, null, null, null, null, null, null);
        TestIo.output("status", result.getStatusCode().value());

        assertEquals(200, result.getStatusCode().value());
    }

    @Test
    void trace_shouldReturnOk() {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(traceLogAppService.trace(anyString(), anyString())).thenReturn(mock(AuditTraceViewAppDto.class));

        TestIo.input("action", "trace");
        var result = controller.trace("trace-1");
        TestIo.output("status", result.getStatusCode().value());

        assertEquals(200, result.getStatusCode().value());
    }

    @Test
    void stats_shouldReturnOk() {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(traceLogAppService.stats(anyString())).thenReturn(new AuditStatsAppDto());

        TestIo.input("action", "stats");
        var result = controller.stats();
        TestIo.output("status", result.getStatusCode().value());

        assertEquals(200, result.getStatusCode().value());
    }

    @Test
    void regionStats_shouldReturnOk() {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(traceLogAppService.regionStats(anyInt(), anyString())).thenReturn(List.of());

        TestIo.input("action", "regionStats");
        var result = controller.regionStats(7);
        TestIo.output("status", result.getStatusCode().value());

        assertEquals(200, result.getStatusCode().value());
    }

    @Test
    void regionIpStats_shouldReturnOk() {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(traceLogAppService.regionIpStats(anyString(), anyString(), anyInt(), anyString(), anyInt(),
                anyInt(), anyString())).thenReturn(new PageResult<>(List.of(), 0L, 1, 20));

        TestIo.input("action", "regionIpStats");
        var result = controller.regionIpStats("浙江省", "杭州市", 7, "ip", 1, 20);
        TestIo.output("status", result.getStatusCode().value());

        assertEquals(200, result.getStatusCode().value());
    }

    @Test
    void operations_withoutToken_shouldThrow() {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.empty());

        TestIo.input("action", "operations_noToken");
        org.junit.jupiter.api.Assertions.assertThrows(
                com.drizzlepal.domains.common.application.exception.AccessDeniedException.class,
                () -> controller.operations(1, 20, null, null, null, null, null, null, null, null));
    }

    @Test
    void stats_withoutToken_shouldThrow() {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.empty());

        TestIo.input("action", "stats_noToken");
        org.junit.jupiter.api.Assertions.assertThrows(
                com.drizzlepal.domains.common.application.exception.AccessDeniedException.class,
                () -> controller.stats());
    }

}
