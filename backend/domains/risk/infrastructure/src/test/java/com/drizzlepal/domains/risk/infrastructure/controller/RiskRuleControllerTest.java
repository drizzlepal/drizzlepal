package com.drizzlepal.domains.risk.infrastructure.controller;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.risk.application.service.RiskAppService;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleDomainValueObj;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = RiskRuleInfraController.class)
@ContextConfiguration(classes = TestWebMvcApplication.class)
class RiskRuleControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RiskAppService riskAdminService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    @Test
    void createRule_shouldReturnCreatedRule() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(riskAdminService.create(any(), any(), any(), org.mockito.ArgumentMatchers.anyInt(), any(), any(), any(),
                any())).thenReturn(rule("rule-1", "R101"));

        TestIo.input("params", "?code=R101&scene=login&priority=10&operatorId=admin");
        TestIo.output("status", 200);
        mockMvc.perform(post("/api/admin/risk/rules").param("code", "R101").param("name", "高频登录拦截")
                .param("scene", "login").param("priority", "10").param("conditionsJson", "[]")
                .param("action", "BLOCK").param("operatorId", "admin")).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("rule-1")).andExpect(jsonPath("$.code").value("R101"))
                .andExpect(jsonPath("$.status").value("ENABLED"));
    }

    @Test
    void page_shouldReturnPagedResult() throws Exception {
        when(riskAdminService.page(any(), any(), any(), any(), org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyInt()))
                        .thenReturn(new PageResult<>(List.of(rule("rule-1", "R101")), 1, 1, 20));

        TestIo.input("params", "?page=1&size=20");
        TestIo.output("status", 200);
        mockMvc.perform(get("/api/admin/risk/rules")).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.records[0].id").value("rule-1"))
                .andExpect(jsonPath("$.records[0].scene").value("login"));
    }

    @Test
    void createRule_missingRequiredParam_shouldReturn400() throws Exception {
        TestIo.input("params", "?code=R101（缺 operatorId）");
        TestIo.output("status", 400);
        mockMvc.perform(post("/api/admin/risk/rules").param("code", "R101").param("name", "高频登录拦截")
                .param("scene", "login").param("priority", "10").param("conditionsJson", "[]").param("action", "BLOCK"))
                .andExpect(status().isBadRequest());
    }

    private RiskRuleDomainValueObj rule(String id, String code) {
        return new RiskRuleDomainValueObj(id, code, "高频登录拦截", "login", 10, "[]", "BLOCK", "命中高频登录", "ENABLED",
                LocalDateTime.of(2026, 10, 31, 10, 0), LocalDateTime.of(2026, 10, 31, 10, 0), "admin", "admin", false);
    }

}
