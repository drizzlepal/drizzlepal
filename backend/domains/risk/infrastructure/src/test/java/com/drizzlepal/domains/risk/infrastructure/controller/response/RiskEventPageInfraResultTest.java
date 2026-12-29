package com.drizzlepal.domains.risk.infrastructure.controller.response;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RiskEventPageInfraResultTest {

    @Test
    void constructor_shouldExposeAllFields() {
        List<RiskEventInfraResult> records = List.of();

        TestIo.input("page", 3);
        RiskEventPageInfraResult result = new RiskEventPageInfraResult(records, 100L, 3, 10);
        TestIo.output("total", result.getTotal());

        assertEquals(records, result.getRecords());
        assertEquals(100L, result.getTotal());
        assertEquals(3, result.getPage());
        assertEquals(10, result.getSize());
    }

}
