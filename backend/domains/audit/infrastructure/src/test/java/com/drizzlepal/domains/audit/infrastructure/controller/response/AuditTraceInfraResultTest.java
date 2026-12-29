package com.drizzlepal.domains.audit.infrastructure.controller.response;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.audit.application.dto.AuditTraceEntryAppDto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AuditTraceInfraResultTest {

    @Test
    void constructor_setsAllFields() {
        List<AuditTraceEntryAppDto> entries = List.of();

        TestIo.input("traceId", "trace-1");
        AuditTraceInfraResult result = new AuditTraceInfraResult("trace-1", entries);
        TestIo.output("traceId", result.getTraceId());

        assertEquals("trace-1", result.getTraceId());
        assertEquals(entries, result.getEntries());
    }

    @Test
    void defaultConstructor_shouldHaveNullDefaults() {
        TestIo.input("call", "defaultConstructor");
        AuditTraceInfraResult result = new AuditTraceInfraResult();
        TestIo.output("traceIdNull", result.getTraceId() == null);

        assertNull(result.getTraceId());
        assertNull(result.getEntries());
    }

}
