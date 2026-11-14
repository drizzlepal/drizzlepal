package com.drizzlepal.domains.medgo.registration.application.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RegistrationShiftUnavailableAppExceptionTestDomainService extends RegistrationShiftUnavailableAppException {

    RegistrationShiftUnavailableAppExceptionTestDomainService() {
        super(new RuntimeException("downstream failed"));
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        RegistrationShiftUnavailableAppException ex = new RegistrationShiftUnavailableAppException(
                new RuntimeException("downstream failed"));
        TestIo.input("cause", "downstream failed");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("RegistrationShiftUnavailableApp", ex.getErrorCode());
        assertEquals("号源服务暂不可用或占号失败,请稍后重试", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
        assertNotNull(ex.getCause());
    }

}
