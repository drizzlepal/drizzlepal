package com.drizzlepal.domains.audit.infrastructure.controller.response;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class RegionIpStatInfraResultTest {

    @Test
    void defaultConstructor_defaultValues() {
        TestIo.input("call", "defaultConstructor");
        RegionIpStatInfraResult result = new RegionIpStatInfraResult();

        assertNull(result.getIp());
        assertNull(result.getProvince());
        assertNull(result.getCity());
        assertEquals(0L, result.getOperationCount());
        assertEquals(0L, result.getAuditCount());
        assertEquals(0L, result.getErrorCount());
        assertNull(result.getLastOccurredAt());
        TestIo.output("defaults", true);
    }

    @Test
    void constructor_setsAllFields() {
        TestIo.input("ip", "1.2.3.4");
        RegionIpStatInfraResult result = new RegionIpStatInfraResult("1.2.3.4", "浙江省", "杭州市", 10L, 5L, 2L,
                "2026-08-12T10:00:00");
        TestIo.output("ip", result.getIp());

        assertEquals("1.2.3.4", result.getIp());
        assertEquals("浙江省", result.getProvince());
        assertEquals("杭州市", result.getCity());
        assertEquals(10L, result.getOperationCount());
        assertEquals(5L, result.getAuditCount());
        assertEquals(2L, result.getErrorCount());
        assertEquals("2026-08-12T10:00:00", result.getLastOccurredAt());
    }

}
