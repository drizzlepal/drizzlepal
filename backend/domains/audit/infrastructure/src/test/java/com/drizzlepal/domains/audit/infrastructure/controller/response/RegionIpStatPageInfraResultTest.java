package com.drizzlepal.domains.audit.infrastructure.controller.response;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RegionIpStatPageInfraResultTest {

    @Test
    void constructor_shouldExposeAllFields() {
        List<RegionIpStatInfraResult> records = List.of();

        TestIo.input("page", 1);
        RegionIpStatPageInfraResult result = new RegionIpStatPageInfraResult(records, 5L, 1, 10);
        TestIo.output("total", result.getTotal());

        assertEquals(records, result.getRecords());
        assertEquals(5L, result.getTotal());
        assertEquals(1, result.getPage());
        assertEquals(10, result.getSize());
    }

}
