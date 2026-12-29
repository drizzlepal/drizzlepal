package com.drizzlepal.domains.audit.infrastructure.controller.response;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertNull;

class AuditInfraResultTest {

    @Test
    void defaultConstructor_allFieldsDefault() {
        TestIo.input("call", "defaultConstructor");
        AuditInfraResult result = new AuditInfraResult();

        assertNull(result.getId());
        assertNull(result.getTraceId());
        assertNull(result.getOccurredAt());
        assertNull(result.getEventType());
        assertNull(result.getIdentifier());
        assertNull(result.getUserId());
        assertNull(result.getUsername());
        assertNull(result.getSessionId());
        assertNull(result.getTerminal());
        assertNull(result.getDeviceId());
        assertNull(result.getClientIp());
        assertNull(result.getUserAgent());
        assertNull(result.getFailReason());
        assertNull(result.getResourceId());
        assertNull(result.getResult());
        TestIo.output("allNull", true);
    }

}
