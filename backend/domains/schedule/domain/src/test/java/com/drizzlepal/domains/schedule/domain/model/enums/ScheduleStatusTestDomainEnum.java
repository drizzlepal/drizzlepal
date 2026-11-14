package com.drizzlepal.domains.schedule.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ScheduleStatusTestDomainEnum implements DomainEnum {

    @Test
    void shouldHaveFourStatuses() {
        ScheduleStatusDomainEnum[] values = ScheduleStatusDomainEnum.values();
        TestIo.input("enum", ScheduleStatusDomainEnum.class.getSimpleName());
        TestIo.output("count", values.length);
        assertEquals(4, values.length);
        assertEquals(ScheduleStatusDomainEnum.PENDING, ScheduleStatusDomainEnum.valueOf("PENDING"));
        assertEquals(ScheduleStatusDomainEnum.IN_PROGRESS, ScheduleStatusDomainEnum.valueOf("IN_PROGRESS"));
        assertEquals(ScheduleStatusDomainEnum.COMPLETED, ScheduleStatusDomainEnum.valueOf("COMPLETED"));
        assertEquals(ScheduleStatusDomainEnum.CANCELLED, ScheduleStatusDomainEnum.valueOf("CANCELLED"));
    }

    @Test
    void shouldThrowForInvalidValue() {
        TestIo.input("value", "INVALID");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> ScheduleStatusDomainEnum.valueOf("INVALID"));
    }

}
