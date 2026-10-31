package com.drizzlepal.domains.risk.infrastructure.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.risk.application.service.RiskEventQueryAppService;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskEventDomainValueObj;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = RiskEventInfraController.class)
@ContextConfiguration(classes = TestWebMvcApplication.class)
class RiskEventControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RiskEventQueryAppService eventQueryService;

    @Test
    void page_shouldReturnPagedResult() throws Exception {
        when(eventQueryService.pageEvents(any())).thenReturn(new PageResult<>(List.of(event("ev-1")), 1, 1, 20));

        TestIo.input("params", "?page=1&size=20&scene=login");
        TestIo.output("status", 200);
        mockMvc.perform(get("/api/admin/risk/events").param("page", "1").param("size", "20").param("scene", "login"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.records[0].id").value("ev-1"))
                .andExpect(jsonPath("$.records[0].scene").value("login"))
                .andExpect(jsonPath("$.records[0].decision").value("BLOCK"));
    }

    @Test
    void page_emptyResult_shouldReturnEmptyRecords() throws Exception {
        when(eventQueryService.pageEvents(any())).thenReturn(new PageResult<>(List.of(), 0, 1, 20));

        TestIo.input("params", "?page=1&size=20");
        TestIo.output("status", 200);
        mockMvc.perform(get("/api/admin/risk/events")).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.records").isEmpty());
    }

    private RiskEventDomainValueObj event(String id) {
        return new RiskEventDomainValueObj(id, "login", "trace-1", "user-1", "u1", "127.0.0.1", "dev-1", 85, "HIGH",
                "BLOCK", "[\"R101\"]", "命中高频登录规则", LocalDateTime.of(2026, 10, 31, 10, 0),
                LocalDateTime.of(2026, 10, 31, 10, 0), "system");
    }

}
