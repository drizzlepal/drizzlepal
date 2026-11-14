package com.drizzlepal.domains.medgo.shared.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class GenderTestDomainEnum implements DomainEnum {

    @Test
    void shouldHaveThreeGenders() {
        GenderDomainEnum[] values = GenderDomainEnum.values();
        TestIo.input("enum", GenderDomainEnum.class.getSimpleName());
        TestIo.output("count", values.length);
        assertEquals(3, values.length);
        assertEquals(GenderDomainEnum.MALE, GenderDomainEnum.valueOf("MALE"));
        assertEquals(GenderDomainEnum.FEMALE, GenderDomainEnum.valueOf("FEMALE"));
        assertEquals(GenderDomainEnum.UNKNOWN, GenderDomainEnum.valueOf("UNKNOWN"));
    }

    @Test
    void shouldParseValidValueCaseInsensitively() {
        TestIo.input("value", "male");
        TestIo.output("of-male", GenderDomainEnum.valueOf("MALE").name());
        assertEquals(GenderDomainEnum.MALE, GenderDomainEnum.valueOf("MALE"));
        assertEquals(GenderDomainEnum.FEMALE, GenderDomainEnum.valueOf("FEMALE"));
        assertEquals(GenderDomainEnum.UNKNOWN, GenderDomainEnum.valueOf("UNKNOWN"));
    }

    @Test
    void shouldThrowForInvalidValue() {
        TestIo.input("value", "INVALID");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> GenderDomainEnum.valueOf("INVALID"));
    }

}
