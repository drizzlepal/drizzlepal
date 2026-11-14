package com.drizzlepal.domains.resume.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ResumeStatusDomainEnumTest implements DomainEnum {

    @Test
    void shouldHaveTwoStatuses() {
        ResumeStatusDomainEnum[] values = ResumeStatusDomainEnum.values();
        TestIo.input("enum", ResumeStatusDomainEnum.class.getSimpleName());
        TestIo.output("count", values.length);
        assertEquals(2, values.length);
        assertEquals(ResumeStatusDomainEnum.DRAFT, ResumeStatusDomainEnum.valueOf("DRAFT"));
        assertEquals(ResumeStatusDomainEnum.COMPLETED, ResumeStatusDomainEnum.valueOf("COMPLETED"));
    }

    @Test
    void shouldThrowForInvalidValue() {
        TestIo.input("value", "INVALID");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> ResumeStatusDomainEnum.valueOf("INVALID"));
    }

}
