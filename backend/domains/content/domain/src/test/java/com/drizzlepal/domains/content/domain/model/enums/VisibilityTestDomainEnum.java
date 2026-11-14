package com.drizzlepal.domains.content.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class VisibilityTestDomainEnum implements DomainEnum {

    @Test
    void shouldHaveTwoVisibilities() {
        VisibilityDomainEnum[] values = VisibilityDomainEnum.values();
        TestIo.input("enum", VisibilityDomainEnum.class.getSimpleName());
        TestIo.output("count", values.length);
        assertEquals(2, values.length);
        assertEquals(VisibilityDomainEnum.PRIVATE, VisibilityDomainEnum.valueOf("PRIVATE"));
        assertEquals(VisibilityDomainEnum.PUBLIC, VisibilityDomainEnum.valueOf("PUBLIC"));
    }

    @Test
    void shouldThrowForInvalidValue() {
        TestIo.input("value", "INVALID");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> VisibilityDomainEnum.valueOf("INVALID"));
    }

}
