package com.drizzlepal.domains.medgo.staffing.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DepartmentNotFoundExceptionDomainExceptionTest extends DepartmentNotFoundExceptionDomainException {

    DepartmentNotFoundExceptionDomainExceptionTest() {
        super("dept-1");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        DepartmentNotFoundExceptionDomainException ex = new DepartmentNotFoundExceptionDomainException("dept-1");
        TestIo.input("departmentId", "dept-1");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("DepartmentNotFound", ex.getErrorCode());
        assertEquals("科室不存在: dept-1", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
