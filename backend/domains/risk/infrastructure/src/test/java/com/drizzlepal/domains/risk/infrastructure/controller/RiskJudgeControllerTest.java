package com.drizzlepal.domains.risk.infrastructure.controller;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.risk.application.service.RiskJudgeAppService;
import com.drizzlepal.domains.risk.domain.model.enums.RiskDecisionDomainEnum;
import com.drizzlepal.domains.risk.domain.model.enums.RiskLevelDomainEnum;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskDecisionResultDomainValueObj;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = RiskJudgeInfraController.class)
@ContextConfiguration(classes = TestWebMvcApplication.class)
class RiskJudgeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RiskJudgeAppService riskJudgeService;

    @Test
    void judge_shouldReturnDecision() throws Exception {
        when(riskJudgeService.judge(anyString(), anyString(), anyString(), any(), any(), any(), any()))
                .thenReturn(new RiskDecisionResultDomainValueObj(RiskDecisionDomainEnum.BLOCK, RiskLevelDomainEnum.HIGH,
                        85, List.of("R101"), "命中高频登录规则"));

        TestIo.input("scene", "login");
        TestIo.output("status", 200);
        mockMvc.perform(get("/api/risk/judge").param("scene", "login").param("userId", "user-1")
                .param("identifier", "u1").param("ip", "127.0.0.1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("BLOCK")).andExpect(jsonPath("$.level").value("HIGH"))
                .andExpect(jsonPath("$.score").value(85)).andExpect(jsonPath("$.hitRuleCodesJson").value("[\"R101\"]"))
                .andExpect(jsonPath("$.message").value("命中高频登录规则"));
    }

    @Test
    void judge_missingScene_shouldReturn400() throws Exception {
        TestIo.input("scene", null);
        TestIo.output("status", 400);
        mockMvc.perform(get("/api/risk/judge").param("userId", "user-1")).andExpect(status().isBadRequest());
    }

}
