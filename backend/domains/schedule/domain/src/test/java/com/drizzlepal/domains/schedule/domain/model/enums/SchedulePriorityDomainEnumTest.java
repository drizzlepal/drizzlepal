package com.drizzlepal.domains.schedule.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class SchedulePriorityDomainEnumTest implements DomainEnum {

    @Test
    void shouldHaveThreePriorities() {
        SchedulePriorityDomainEnum[] values = SchedulePriorityDomainEnum.values();
        TestIo.input("enum", SchedulePriorityDomainEnum.class.getSimpleName());
        TestIo.output("count", values.length);
        assertEquals(3, values.length);
        assertEquals(SchedulePriorityDomainEnum.LOW, SchedulePriorityDomainEnum.valueOf("LOW"));
        assertEquals(SchedulePriorityDomainEnum.MEDIUM, SchedulePriorityDomainEnum.valueOf("MEDIUM"));
        assertEquals(SchedulePriorityDomainEnum.HIGH, SchedulePriorityDomainEnum.valueOf("HIGH"));
    }

    @Test
    void shouldThrowForInvalidValue() {
        TestIo.input("value", "INVALID");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> SchedulePriorityDomainEnum.valueOf("INVALID"));
    }

}
