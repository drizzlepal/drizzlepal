package com.drizzlepal.domains.risk.infrastructure.controller.response;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class RiskEventInfraResultTest {

    @Test
    void constructor_shouldExposeAllFields() {
        LocalDateTime occurredAt = LocalDateTime.of(2026, 8, 12, 10, 0);
        LocalDateTime createdAt = LocalDateTime.of(2026, 8, 12, 11, 0);

        TestIo.input("id", "evt-1");
        RiskEventInfraResult result = new RiskEventInfraResult("evt-1", "login", "trace-1", "user-1", "dev-1",
                "1.2.3.4", "device-1", 85, "HIGH", "BLOCK", "[\"rule-a\"]", "命中规则", occurredAt, createdAt);
        TestIo.output("id", result.getId());
        TestIo.output("riskScore", result.getRiskScore());

        assertEquals("evt-1", result.getId());
        assertEquals("login", result.getScene());
        assertEquals("trace-1", result.getTraceId());
        assertEquals("user-1", result.getUserId());
        assertEquals("dev-1", result.getIdentifier());
        assertEquals("1.2.3.4", result.getIp());
        assertEquals("device-1", result.getDeviceId());
        assertEquals(85, result.getRiskScore());
        assertEquals("HIGH", result.getRiskLevel());
        assertEquals("BLOCK", result.getDecision());
        assertEquals("[\"rule-a\"]", result.getHitRuleCodesJson());
        assertEquals("命中规则", result.getMessage());
        assertEquals(occurredAt, result.getOccurredAt());
        assertEquals(createdAt, result.getCreatedAt());
    }

    @Test
    void defaultConstructor_shouldHaveNullAndZeroDefaults() {
        TestIo.input("call", "defaultConstructor");
        RiskEventInfraResult result = new RiskEventInfraResult();
        TestIo.output("riskScore", result.getRiskScore());

        assertNull(result.getId());
        assertNull(result.getScene());
        assertEquals(0, result.getRiskScore());
        assertNull(result.getDecision());
    }

}
