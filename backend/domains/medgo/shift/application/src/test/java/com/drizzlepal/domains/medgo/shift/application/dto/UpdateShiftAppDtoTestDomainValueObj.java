package com.drizzlepal.domains.medgo.shift.application.dto;

import java.math.BigDecimal;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class UpdateShiftAppDtoTestDomainValueObj implements ApplicationDto {

    @Test
    void shouldConstructAndReturnGetters() {
        UpdateShiftAppDto dto = new UpdateShiftAppDto("shift-1", "09:00-13:00", new BigDecimal("60.00"), 30);
        TestIo.input("id", "shift-1");
        TestIo.output("timeRange", dto.getTimeRange());
        assertEquals("shift-1", dto.getId());
        assertEquals("09:00-13:00", dto.getTimeRange());
        assertEquals(new BigDecimal("60.00"), dto.getFee());
        assertEquals(30, dto.getTotalQuota());
    }

}
