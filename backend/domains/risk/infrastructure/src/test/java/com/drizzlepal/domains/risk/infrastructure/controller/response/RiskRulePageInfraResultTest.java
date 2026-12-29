package com.drizzlepal.domains.risk.infrastructure.controller.response;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RiskRulePageInfraResultTest {

    @Test
    void constructor_shouldExposeAllFields() {
        List<RiskRuleInfraResult> records = List.of();

        TestIo.input("page", 2);
        RiskRulePageInfraResult result = new RiskRulePageInfraResult(records, 42L, 2, 20);
        TestIo.output("total", result.getTotal());

        assertEquals(records, result.getRecords());
        assertEquals(42L, result.getTotal());
        assertEquals(2, result.getPage());
        assertEquals(20, result.getSize());
    }

}
