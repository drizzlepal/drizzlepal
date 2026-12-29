package com.drizzlepal.domains.audit.infrastructure.controller.response;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AuditStatsInfraResultTest {

    @Test
    void constructor_setsAllFields() {
        TestIo.input("operationTotal", 100L);
        AuditStatsInfraResult result = new AuditStatsInfraResult(100L, 90L, 10L, 5L);
        TestIo.output("operationTotal", result.getOperationTotal());

        assertEquals(100L, result.getOperationTotal());
        assertEquals(90L, result.getAuditSuccessCount());
        assertEquals(10L, result.getAuditFailCount());
        assertEquals(5L, result.getRuntimeErrorCount());
    }

    @Test
    void defaultConstructor_defaultValues() {
        TestIo.input("call", "defaultConstructor");
        AuditStatsInfraResult result = new AuditStatsInfraResult();
        TestIo.output("operationTotal", result.getOperationTotal());

        assertEquals(0L, result.getOperationTotal());
        assertEquals(0L, result.getAuditSuccessCount());
        assertEquals(0L, result.getAuditFailCount());
        assertEquals(0L, result.getRuntimeErrorCount());
    }

}
