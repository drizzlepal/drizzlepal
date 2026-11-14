package com.drizzlepal.domains.resume.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class SkillNotFoundExceptionDomainExceptionTest extends SkillNotFoundExceptionDomainException {

    SkillNotFoundExceptionDomainExceptionTest() {
        super("skill-1");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        SkillNotFoundExceptionDomainException ex = new SkillNotFoundExceptionDomainException("skill-1");
        TestIo.input("skillId", "skill-1");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("SkillNotFound", ex.getErrorCode());
        assertEquals("技能不存在: skill-1", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
