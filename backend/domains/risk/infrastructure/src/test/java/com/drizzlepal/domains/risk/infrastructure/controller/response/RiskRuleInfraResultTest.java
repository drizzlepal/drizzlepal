package com.drizzlepal.domains.risk.infrastructure.controller.response;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class RiskRuleInfraResultTest {

    @Test
    void constructor_shouldExposeAllFields() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 8, 12, 10, 0);
        LocalDateTime updatedAt = LocalDateTime.of(2026, 8, 12, 11, 0);

        TestIo.input("id", "rule-1");
        RiskRuleInfraResult result = new RiskRuleInfraResult("rule-1", "CODE-1", "规则名", "login", 1,
                "{\"a\":1}", "BLOCK", "描述", "ENABLED", createdAt, updatedAt, "admin", "owner");
        TestIo.output("id", result.getId());
        TestIo.output("priority", result.getPriority());

        assertEquals("rule-1", result.getId());
        assertEquals("CODE-1", result.getCode());
        assertEquals("规则名", result.getName());
        assertEquals("login", result.getScene());
        assertEquals(1, result.getPriority());
        assertEquals("{\"a\":1}", result.getConditionsJson());
        assertEquals("BLOCK", result.getAction());
        assertEquals("描述", result.getMessage());
        assertEquals("ENABLED", result.getStatus());
        assertEquals(createdAt, result.getCreatedAt());
        assertEquals(updatedAt, result.getUpdatedAt());
        assertEquals("admin", result.getCreatedBy());
        assertEquals("owner", result.getUpdatedBy());
    }

    @Test
    void defaultConstructor_shouldHaveNullAndZeroDefaults() {
        TestIo.input("call", "defaultConstructor");
        RiskRuleInfraResult result = new RiskRuleInfraResult();
        TestIo.output("priority", result.getPriority());

        assertNull(result.getId());
        assertNull(result.getCode());
        assertEquals(0, result.getPriority());
        assertNull(result.getStatus());
    }

}
