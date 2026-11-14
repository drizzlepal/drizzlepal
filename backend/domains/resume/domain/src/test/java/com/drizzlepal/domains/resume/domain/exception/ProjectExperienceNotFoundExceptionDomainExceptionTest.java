package com.drizzlepal.domains.resume.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ProjectExperienceNotFoundExceptionDomainExceptionTest extends ProjectExperienceNotFoundExceptionDomainException {

    ProjectExperienceNotFoundExceptionDomainExceptionTest() {
        super("proj-1");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        ProjectExperienceNotFoundExceptionDomainException ex = new ProjectExperienceNotFoundExceptionDomainException(
                "proj-1");
        TestIo.input("projectId", "proj-1");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("ProjectExperienceNotFound", ex.getErrorCode());
        assertEquals("项目经历不存在: proj-1", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
