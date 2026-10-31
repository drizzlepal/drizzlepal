package com.drizzlepal.domains.risk.infrastructure.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.risk.application.dto.RuleStatsAppDto;
import com.drizzlepal.domains.risk.application.service.RiskAppService;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = RiskRuleReadInfraController.class)
@ContextConfiguration(classes = TestWebMvcApplication.class)
class RiskRuleReadControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RiskAppService riskAdminService;

    @Test
    void stats_shouldReturnRuleCounts() throws Exception {
        when(riskAdminService.stats()).thenReturn(new RuleStatsAppDto(10, 6, 4));

        TestIo.input("path", "/api/admin/risk/rules/stats");
        TestIo.output("status", 200);
        mockMvc.perform(get("/api/admin/risk/rules/stats")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRules").value(10)).andExpect(jsonPath("$.enabledRules").value(6))
                .andExpect(jsonPath("$.disabledRules").value(4));
    }

    @Test
    void stats_unknownPath_shouldReturn404() throws Exception {
        TestIo.input("path", "/api/admin/risk/rules/unknown");
        TestIo.output("status", 404);
        mockMvc.perform(get("/api/admin/risk/rules/unknown")).andExpect(status().isNotFound());
    }

}
