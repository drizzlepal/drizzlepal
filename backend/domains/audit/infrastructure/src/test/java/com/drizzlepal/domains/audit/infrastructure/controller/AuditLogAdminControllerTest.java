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
import com.drizzlepal.domains.audit.application.dto.RegionIpStatAppDto;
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

    @Test
    void regionIpStats_shouldReturnPagedIpStats() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(traceLogAdminService.regionIpStats(eq("广东省"), eq("广州市"), eq(7), eq(null), eq(1), eq(20), eq("user-1")))
                .thenReturn(new PageResult<>(List.of(
                        new RegionIpStatAppDto("192.168.1.10", "广东省", "广州市", 10, 5, 2, "2026-11-19T10:00:00"),
                        new RegionIpStatAppDto("10.0.0.5", "广东省", "广州市", 3, 1, 0, "2026-11-19T09:30:00")), 2L, 1, 20));

        TestIo.input("province", "广东省");
        TestIo.input("city", "广州市");
        TestIo.input("days", 7);
        TestIo.output("status", 200);
        TestIo.output("total", 2);
        mockMvc.perform(get("/api/admin/logs/stats/region/ips")
                        .param("province", "广东省")
                        .param("city", "广州市")
                        .param("days", "7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.records[0].ip").value("192.168.1.10"))
                .andExpect(jsonPath("$.records[0].operationCount").value(10))
                .andExpect(jsonPath("$.records[0].auditCount").value(5))
                .andExpect(jsonPath("$.records[0].errorCount").value(2))
                .andExpect(jsonPath("$.records[1].ip").value("10.0.0.5"))
                .andExpect(jsonPath("$.records[1].operationCount").value(3));
    }

    @Test
    void regionIpStats_withKeywordFilter_shouldReturnFiltered() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(traceLogAdminService.regionIpStats(eq("广东省"), eq(null), eq(7), eq("192.168"), eq(1), eq(20), eq("user-1")))
                .thenReturn(new PageResult<>(List.of(
                        new RegionIpStatAppDto("192.168.1.10", "广东省", "广州市", 10, 5, 2, "2026-11-19T10:00:00")), 1L, 1, 20));

        TestIo.input("province", "广东省");
        TestIo.input("keyword", "192.168");
        TestIo.output("status", 200);
        TestIo.output("total", 1);
        mockMvc.perform(get("/api/admin/logs/stats/region/ips")
                        .param("province", "广东省")
                        .param("keyword", "192.168"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.records[0].ip").value("192.168.1.10"));
    }

    @Test
    void regionIpStats_withoutProvince_shouldReturn400() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));

        TestIo.input("province", null);
        TestIo.output("status", 400);
        mockMvc.perform(get("/api/admin/logs/stats/region/ips")
                        .param("city", "广州市"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void regionIpStats_daysOver90_shouldBeTruncatedTo90() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(traceLogAdminService.regionIpStats(eq("广东省"), eq(null), eq(90), eq(null), eq(1), eq(20), eq("user-1")))
                .thenReturn(new PageResult<>(List.of(), 0L, 1, 20));

        TestIo.input("province", "广东省");
        TestIo.input("days", 100);
        TestIo.output("status", 200);
        TestIo.output("total", 0);
        mockMvc.perform(get("/api/admin/logs/stats/region/ips")
                        .param("province", "广东省")
                        .param("days", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void regionIpStats_daysUnder1_shouldBeTruncatedTo1() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(traceLogAdminService.regionIpStats(eq("广东省"), eq(null), eq(1), eq(null), eq(1), eq(20), eq("user-1")))
                .thenReturn(new PageResult<>(List.of(), 0L, 1, 20));

        TestIo.input("province", "广东省");
        TestIo.input("days", 0);
        TestIo.output("status", 200);
        TestIo.output("total", 0);
        mockMvc.perform(get("/api/admin/logs/stats/region/ips")
                        .param("province", "广东省")
                        .param("days", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void regionIpStats_pageSizeOver100_shouldBeCappedAt100() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(traceLogAdminService.regionIpStats(eq("广东省"), eq(null), eq(7), eq(null), eq(1), eq(100), eq("user-1")))
                .thenReturn(new PageResult<>(List.of(), 0L, 1, 100));

        TestIo.input("province", "广东省");
        TestIo.input("size", 200);
        TestIo.output("status", 200);
        TestIo.output("size", 100);
        mockMvc.perform(get("/api/admin/logs/stats/region/ips")
                        .param("province", "广东省")
                        .param("size", "200"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100));
    }

}
