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
import com.drizzlepal.domains.audit.application.service.AuditLogAppService;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationAuditRecordDomainValueObj;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AuditLogAdminInfraController.class)
@ContextConfiguration(classes = TestWebMvcApplication.class)
class AuditLogAdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuditLogAppService auditLogAdminService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    @Test
    void operations_shouldReturnPagedOperationLogs() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(auditLogAdminService.pageOperations(any(), eq("user-1")))
                .thenReturn(new PageResult<>(List.of(new OperationAuditRecordDomainValueObj("op-1", "trace-1",
                        LocalDateTime.of(2026, 8, 12, 10, 0), "user-1", "tester", "agentic-provider", "create",
                        "POST", "/api/agentic/providers", "provider", "p-1", "{}", "SUCCESS", null, "127.0.0.1",
                        "JUnit", null, 12)), 1, 1, 20));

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
        when(auditLogAdminService.stats("user-1")).thenReturn(new AuditStatsAppDto(12, 5, 2, 3));

        TestIo.input("operatorId", "user-1");
        TestIo.output("status", 200);
        TestIo.output("operationTotal", 12);
        mockMvc.perform(get("/api/admin/logs/stats")).andExpect(status().isOk())
                .andExpect(jsonPath("$.operationTotal").value(12))
                .andExpect(jsonPath("$.loginSuccessCount").value(5))
                .andExpect(jsonPath("$.loginFailCount").value(2))
                .andExpect(jsonPath("$.runtimeErrorCount").value(3));
    }

}
