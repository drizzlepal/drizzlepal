package com.drizzlepal.domains.audit.infrastructure.controller.response;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertNull;

class OperationLogInfraResultTest {

    @Test
    void defaultConstructor_allFieldsDefault() {
        TestIo.input("call", "defaultConstructor");
        OperationLogInfraResult result = new OperationLogInfraResult();

        assertNull(result.getId());
        assertNull(result.getTraceId());
        assertNull(result.getOccurredAt());
        assertNull(result.getUserId());
        assertNull(result.getUsername());
        assertNull(result.getModule());
        assertNull(result.getAction());
        assertNull(result.getMethod());
        assertNull(result.getPath());
        assertNull(result.getParamsDigest());
        assertNull(result.getResult());
        assertNull(result.getErrorCode());
        assertNull(result.getClientIp());
        assertNull(result.getUserAgent());
        assertNull(result.getDeviceId());
        assertNull(result.getCostMs());
        TestIo.output("allNull", true);
    }

}
