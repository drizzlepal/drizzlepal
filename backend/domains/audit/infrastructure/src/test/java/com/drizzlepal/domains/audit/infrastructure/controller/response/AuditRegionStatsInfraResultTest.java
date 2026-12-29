package com.drizzlepal.domains.audit.infrastructure.controller.response;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AuditRegionStatsInfraResultTest {

    @Test
    void constructor_shouldExposeAllFields() {
        List<RegionStatInfraResult> stats = List.of();

        TestIo.input("statsSize", stats.size());
        AuditRegionStatsInfraResult result = new AuditRegionStatsInfraResult(stats);
        TestIo.output("statsSize", result.getStats().size());

        assertEquals(stats, result.getStats());
        assertEquals(0, result.getStats().size());
    }

    @Test
    void defaultConstructor_shouldHaveNullDefaults() {
        TestIo.input("call", "defaultConstructor");
        AuditRegionStatsInfraResult result = new AuditRegionStatsInfraResult();
        TestIo.output("statsNull", result.getStats() == null);

        assertNull(result.getStats());
    }

}
