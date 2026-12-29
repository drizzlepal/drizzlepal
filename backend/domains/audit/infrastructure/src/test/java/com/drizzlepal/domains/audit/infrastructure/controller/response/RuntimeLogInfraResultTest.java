package com.drizzlepal.domains.audit.infrastructure.controller.response;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertNull;

class RuntimeLogInfraResultTest {

    @Test
    void defaultConstructor_allFieldsDefault() {
        TestIo.input("call", "defaultConstructor");
        RuntimeLogInfraResult result = new RuntimeLogInfraResult();

        assertNull(result.getId());
        assertNull(result.getOccurredAt());
        assertNull(result.getLevel());
        assertNull(result.getTraceId());
        assertNull(result.getService());
        assertNull(result.getLogger());
        assertNull(result.getThread());
        assertNull(result.getMessage());
        assertNull(result.getException());
        assertNull(result.getDeviceId());
        TestIo.output("allNull", true);
    }

}
