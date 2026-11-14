package com.drizzlepal.domains.audit.infrastructure.controller;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.audit.application.dto.AuditStatsAppDto;
import com.drizzlepal.domains.audit.application.dto.AuditTraceViewAppDto;
import com.drizzlepal.domains.audit.application.dto.RegionStatAppDto;
import com.drizzlepal.domains.audit.application.service.TraceLogAppService;
import com.drizzlepal.domains.audit.domain.model.valueobject.AuthAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.AuthAuditEventTypeDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogRecordDomainValueObj;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = TraceLogAdminInfraController.class)
@ContextConfiguration(classes = TestWebMvcApplication.class)
class TraceLogAdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TraceLogAppService traceLogAdminService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    @Test
    void operations_shouldReturnPagedOperationLogs() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(traceLogAdminService.pageOperations(any(), eq("user-1")))
                .thenReturn(new PageResult<>(List.of(new OperationAuditRecordDomainValueObj("op-1", "trace-1",
                        LocalDateTime.of(2026, 8, 12, 10, 0), "user-1", "tester", "agentic-provider", "create", "POST",
                        "/api/agentic/providers", "{}", "SUCCESS", null, "127.0.0.1", "JUnit", null, 12)), 1, 1, 20));

        TestIo.input("page", 1);
        TestIo.output("status", 200);
        TestIo.output("total", 1);
        mockMvc.perform(get("/api/admin/logs/operations")).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.records[0].id").value("op-1"))
                .andExpect(jsonPath("$.records[0].module").value("agentic-provider"))
                .andExpect(jsonPath("$.records[0].result").value("SUCCESS"));
    }

    @Test
    void stats_shouldReturnOverview() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(traceLogAdminService.stats("user-1")).thenReturn(new AuditStatsAppDto(12, 5, 2, 3));

        TestIo.input("operatorId", "user-1");
        TestIo.output("status", 200);
        TestIo.output("operationTotal", 12);
        mockMvc.perform(get("/api/admin/logs/stats")).andExpect(status().isOk())
                .andExpect(jsonPath("$.operationTotal").value(12)).andExpect(jsonPath("$.auditSuccessCount").value(5))
                .andExpect(jsonPath("$.auditFailCount").value(2)).andExpect(jsonPath("$.runtimeErrorCount").value(3));
    }

    @Test
    void regionStats_shouldReturnMergedRegionStats() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(traceLogAdminService.regionStats(7, "user-1")).thenReturn(List
                .of(new RegionStatAppDto("浙江省", "杭州市", 12, 5, 9, 1), new RegionStatAppDto("北京市", "北京市", 4, 0, 3, 0)));

        TestIo.input("days", 7);
        TestIo.output("status", 200);
        TestIo.output("stats.size", 2);
        mockMvc.perform(get("/api/admin/logs/stats/region")).andExpect(status().isOk())
                .andExpect(jsonPath("$.stats[0].province").value("浙江省"))
                .andExpect(jsonPath("$.stats[0].operationCount").value(12))
                .andExpect(jsonPath("$.stats[0].auditCount").value(5))
                .andExpect(jsonPath("$.stats[1].province").value("北京市"))
                .andExpect(jsonPath("$.stats[1].operationCount").value(4));
    }

    @Test
    void operationDetail_shouldReturnOperationLogDetail() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(traceLogAdminService.operationDetail("op-1", "user-1"))
                .thenReturn(new OperationAuditRecordDomainValueObj("op-1", "trace-1",
                        LocalDateTime.of(2026, 8, 12, 10, 0), "user-1", "tester", "agentic-provider", "create", "POST",
                        "/api/agentic/providers", "{}", "SUCCESS", null, "127.0.0.1", "JUnit", null, 12));

        TestIo.input("id", "op-1");
        TestIo.output("status", 200);
        TestIo.output("record.id", "op-1");
        mockMvc.perform(get("/api/admin/logs/operations/{id}", "op-1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("op-1"))
                .andExpect(jsonPath("$.module").value("agentic-provider"))
                .andExpect(jsonPath("$.action").value("create"));
    }

    @Test
    void logins_shouldReturnPagedAuthAudits() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(traceLogAdminService.pageAuthAudits(any(), eq("user-1")))
                .thenReturn(new PageResult<>(List.of(new AuthAuditRecordDomainValueObj("lg-1", "trace-1",
                        LocalDateTime.of(2026, 8, 12, 10, 0), AuthAuditEventTypeDomainValueObj.LOGIN_SUCCESS, "admin",
                        "super.admin.user", "admin", "sess-1", "WEB", "d1", "127.0.0.1", "ua", null, null, null, null)),
                        1, 1, 20));

        TestIo.input("eventType", AuthAuditEventTypeDomainValueObj.LOGIN_SUCCESS);
        TestIo.output("status", 200);
        TestIo.output("total", 1);
        mockMvc.perform(get("/api/admin/logs/logins")).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.records[0].id").value("lg-1"))
                .andExpect(jsonPath("$.records[0].eventType").value("LOGIN_SUCCESS"));
    }

    @Test
    void runtime_shouldReturnPagedRuntimeLogs() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(traceLogAdminService.pageRuntime(any(), eq("user-1")))
                .thenReturn(new PageResult<>(List.of(new RuntimeLogRecordDomainValueObj(1L,
                        LocalDateTime.of(2026, 8, 12, 10, 0), "ERROR", "trace-1", "audit-svc", "com.example.Demo",
                        "main", "boom", "RuntimeException: boom", null)), 1, 1, 20));

        TestIo.input("level", "ERROR");
        TestIo.output("status", 200);
        TestIo.output("total", 1);
        mockMvc.perform(get("/api/admin/logs/runtime")).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.records[0].level").value("ERROR"))
                .andExpect(jsonPath("$.records[0].service").value("audit-svc"));
    }

    @Test
    void trace_shouldReturnTraceView() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(traceLogAdminService.trace("trace-1", "user-1"))
                .thenReturn(new AuditTraceViewAppDto("trace-1", List.of()));

        TestIo.input("traceId", "trace-1");
        TestIo.output("status", 200);
        TestIo.output("view.traceId", "trace-1");
        mockMvc.perform(get("/api/admin/logs/trace").param("traceId", "trace-1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.traceId").value("trace-1"));
    }

    @Test
    void regionStats_daysOver90_shouldBeTruncatedTo90() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(traceLogAdminService.regionStats(90, "user-1")).thenReturn(List.of());

        TestIo.input("days", 100);
        TestIo.output("status", 200);
        TestIo.output("stats.size", 0);
        mockMvc.perform(get("/api/admin/logs/stats/region").param("days", "100")).andExpect(status().isOk())
                .andExpect(jsonPath("$.stats").isEmpty());
    }

    @Test
    void regionStats_daysUnder1_shouldBeTruncatedTo1() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(traceLogAdminService.regionStats(1, "user-1")).thenReturn(List.of());

        TestIo.input("days", 0);
        TestIo.output("status", 200);
        TestIo.output("stats.size", 0);
        mockMvc.perform(get("/api/admin/logs/stats/region").param("days", "0")).andExpect(status().isOk())
                .andExpect(jsonPath("$.stats").isEmpty());
    }

}
