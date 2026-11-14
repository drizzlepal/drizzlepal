package com.drizzlepal.domains.medgo.shift.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ShiftAppDtoTestDomainValueObj implements ApplicationDto {

    @Test
    void shouldConstructAndReturnGetters() {
        ShiftAppDto dto = new ShiftAppDto("shift-1", "doctor-1", "张三", "dept-1", "心内科",
                LocalDate.of(2026, 1, 15), SlotPeriodDomainEnum.MORNING, "08:00-12:00",
                new BigDecimal("50.00"), 20, 5, 15, "OPEN");
        TestIo.input("id", "shift-1");
        TestIo.output("doctorName", dto.getDoctorName());
        assertEquals("shift-1", dto.getId());
        assertEquals("doctor-1", dto.getDoctorId());
        assertEquals("张三", dto.getDoctorName());
        assertEquals("dept-1", dto.getDeptId());
        assertEquals("心内科", dto.getDeptName());
        assertEquals(LocalDate.of(2026, 1, 15), dto.getDate());
        assertEquals(SlotPeriodDomainEnum.MORNING, dto.getPeriod());
        assertEquals("08:00-12:00", dto.getTimeRange());
        assertEquals(new BigDecimal("50.00"), dto.getFee());
        assertEquals(20, dto.getTotalQuota());
        assertEquals(5, dto.getBookedQuota());
        assertEquals(15, dto.getAvailableQuota());
        assertEquals("OPEN", dto.getStatus());
    }

}
