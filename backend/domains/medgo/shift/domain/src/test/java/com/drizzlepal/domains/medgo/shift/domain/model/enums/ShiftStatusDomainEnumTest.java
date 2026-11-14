package com.drizzlepal.domains.medgo.shift.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ShiftStatusDomainEnumTest implements DomainEnum {

    @Test
    void shouldHaveTwoStatuses() {
        ShiftStatusDomainEnum[] values = ShiftStatusDomainEnum.values();
        TestIo.input("enum", ShiftStatusDomainEnum.class.getSimpleName());
        TestIo.output("count", values.length);
        assertEquals(2, values.length);
        assertEquals(ShiftStatusDomainEnum.OPEN, ShiftStatusDomainEnum.valueOf("OPEN"));
        assertEquals(ShiftStatusDomainEnum.CLOSED, ShiftStatusDomainEnum.valueOf("CLOSED"));
    }

    @Test
    void shouldThrowForInvalidValue() {
        TestIo.input("value", "INVALID");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> ShiftStatusDomainEnum.valueOf("INVALID"));
    }

}
