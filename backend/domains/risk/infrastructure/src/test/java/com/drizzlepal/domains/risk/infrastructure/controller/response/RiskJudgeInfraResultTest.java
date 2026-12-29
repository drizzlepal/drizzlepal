package com.drizzlepal.domains.risk.infrastructure.controller.response;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class RiskJudgeInfraResultTest {

    @Test
    void constructor_shouldExposeAllFields() {
        TestIo.input("decision", "CHALLENGE");
        RiskJudgeInfraResult result = new RiskJudgeInfraResult("CHALLENGE", "HIGH", 85, "[\"rule-a\"]", "触发挑战",
                "trace-1", "captcha-1");
        TestIo.output("score", result.getScore());

        assertEquals("CHALLENGE", result.getDecision());
        assertEquals("HIGH", result.getLevel());
        assertEquals(85, result.getScore());
        assertEquals("[\"rule-a\"]", result.getHitRuleCodesJson());
        assertEquals("触发挑战", result.getMessage());
        assertEquals("trace-1", result.getTraceId());
        assertEquals("captcha-1", result.getCaptchaId());
    }

    @Test
    void defaultConstructor_shouldHaveNullAndZeroDefaults() {
        TestIo.input("call", "defaultConstructor");
        RiskJudgeInfraResult result = new RiskJudgeInfraResult();
        TestIo.output("score", result.getScore());

        assertNull(result.getDecision());
        assertNull(result.getLevel());
        assertEquals(0, result.getScore());
        assertNull(result.getCaptchaId());
    }

}
