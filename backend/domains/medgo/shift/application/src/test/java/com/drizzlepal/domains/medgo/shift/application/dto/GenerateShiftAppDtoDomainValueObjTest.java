package com.drizzlepal.domains.medgo.shift.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class GenerateShiftAppDtoDomainValueObjTest implements ApplicationDto {

    @Test
    void shouldConstructAndReturnGetters() {
        GenerateShiftAppDto dto = new GenerateShiftAppDto("doctor-1", LocalDate.of(2026, 1, 15), 3,
                List.of(SlotPeriodDomainEnum.MORNING, SlotPeriodDomainEnum.AFTERNOON),
                "08:00-12:00", new BigDecimal("50.00"), 20);
        TestIo.input("doctorId", "doctor-1");
        TestIo.output("days", dto.getDays());
        assertEquals("doctor-1", dto.getDoctorId());
        assertEquals(LocalDate.of(2026, 1, 15), dto.getStartDate());
        assertEquals(3, dto.getDays());
        assertEquals(2, dto.getPeriods().size());
        assertEquals("08:00-12:00", dto.getTimeRange());
        assertEquals(new BigDecimal("50.00"), dto.getFee());
        assertEquals(20, dto.getTotalQuota());
    }

}
