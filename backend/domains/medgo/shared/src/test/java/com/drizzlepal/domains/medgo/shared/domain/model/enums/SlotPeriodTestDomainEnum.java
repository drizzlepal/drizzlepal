package com.drizzlepal.domains.medgo.shared.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class SlotPeriodTestDomainEnum implements DomainEnum {

    @Test
    void shouldHaveThreePeriods() {
        SlotPeriodDomainEnum[] values = SlotPeriodDomainEnum.values();
        TestIo.input("enum", SlotPeriodDomainEnum.class.getSimpleName());
        TestIo.output("count", values.length);
        assertEquals(3, values.length);
        assertEquals(SlotPeriodDomainEnum.MORNING, SlotPeriodDomainEnum.valueOf("MORNING"));
        assertEquals(SlotPeriodDomainEnum.AFTERNOON, SlotPeriodDomainEnum.valueOf("AFTERNOON"));
        assertEquals(SlotPeriodDomainEnum.NIGHT, SlotPeriodDomainEnum.valueOf("NIGHT"));
    }

    @Test
    void shouldParseValidValueCaseInsensitively() {
        TestIo.input("value", "morning");
        TestIo.output("of-morning", SlotPeriodDomainEnum.valueOf("MORNING").name());
        assertEquals(SlotPeriodDomainEnum.MORNING, SlotPeriodDomainEnum.valueOf("MORNING"));
        assertEquals(SlotPeriodDomainEnum.NIGHT, SlotPeriodDomainEnum.valueOf("NIGHT"));
    }

    @Test
    void shouldThrowForInvalidValue() {
        TestIo.input("value", "INVALID");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> SlotPeriodDomainEnum.valueOf("INVALID"));
    }

}
