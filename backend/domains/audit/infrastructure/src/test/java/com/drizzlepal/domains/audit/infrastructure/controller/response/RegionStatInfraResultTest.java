package com.drizzlepal.domains.audit.infrastructure.controller.response;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class RegionStatInfraResultTest {

    @Test
    void defaultConstructor_defaultValues() {
        TestIo.input("call", "defaultConstructor");
        RegionStatInfraResult result = new RegionStatInfraResult();

        assertNull(result.getProvince());
        assertNull(result.getCity());
        assertEquals(0L, result.getOperationCount());
        assertEquals(0L, result.getAuditCount());
        assertEquals(0L, result.getUniqueIpCount());
        assertEquals(0L, result.getErrorCount());
        TestIo.output("defaults", true);
    }

    @Test
    void constructor_setsAllFields() {
        TestIo.input("province", "浙江省");
        RegionStatInfraResult result = new RegionStatInfraResult("浙江省", "杭州市", 10L, 5L, 3L, 1L);
        TestIo.output("province", result.getProvince());

        assertEquals("浙江省", result.getProvince());
        assertEquals("杭州市", result.getCity());
        assertEquals(10L, result.getOperationCount());
        assertEquals(5L, result.getAuditCount());
        assertEquals(3L, result.getUniqueIpCount());
        assertEquals(1L, result.getErrorCount());
    }

}
