package com.drizzlepal.domains.medgo.shared.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DoctorNotFoundTestDomainException extends DoctorNotFoundDomainException {

    DoctorNotFoundTestDomainException() {
        super("D-1");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        DoctorNotFoundDomainException ex = new DoctorNotFoundDomainException("D-1");
        TestIo.input("doctorId", "D-1");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("DoctorNotFoundDomain", ex.getErrorCode());
        assertEquals("医生不存在: D-1", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

    @Test
    void shouldSupportMessageAndCauseConstructorsOfBaseClass() {
        DomainException ex = new DomainException("消息", new IllegalStateException("root")) {
        };
        TestIo.input("message", "消息");
        TestIo.output("causeMessage", ex.getCause().getMessage());
        assertEquals("消息", ex.getMessage());
        assertEquals("root", ex.getCause().getMessage());
    }

}
