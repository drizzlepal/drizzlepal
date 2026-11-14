package com.drizzlepal.domains.medgo.shift.infrastructure.controller.response;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;

import static org.junit.jupiter.api.Assertions.*;

class ShiftInfraResultTest {

    @Test
    void getters_shouldReturnAllFields() {
        ShiftInfraResult result = new ShiftInfraResult("shift-1", "doctor-1", "张三", "dept-1", "内科",
                LocalDate.of(2026, 8, 13), SlotPeriodDomainEnum.MORNING, "08:00-12:00", new BigDecimal("45.00"),
                20, 3, 17, "OPEN");

        TestIo.input("id", result.getId());
        TestIo.output("id", result.getId());
        TestIo.output("doctorId", result.getDoctorId());
        TestIo.output("doctorName", result.getDoctorName());
        TestIo.output("deptId", result.getDeptId());
        TestIo.output("deptName", result.getDeptName());
        TestIo.output("date", result.getDate());
        TestIo.output("period", result.getPeriod());
        TestIo.output("timeRange", result.getTimeRange());
        TestIo.output("fee", result.getFee());
        TestIo.output("totalQuota", result.getTotalQuota());
        TestIo.output("bookedQuota", result.getBookedQuota());
        TestIo.output("availableQuota", result.getAvailableQuota());
        TestIo.output("status", result.getStatus());

        assertEquals("shift-1", result.getId());
        assertEquals("doctor-1", result.getDoctorId());
        assertEquals("张三", result.getDoctorName());
        assertEquals("dept-1", result.getDeptId());
        assertEquals("内科", result.getDeptName());
        assertEquals(LocalDate.of(2026, 8, 13), result.getDate());
        assertEquals(SlotPeriodDomainEnum.MORNING, result.getPeriod());
        assertEquals("08:00-12:00", result.getTimeRange());
        assertEquals(new BigDecimal("45.00"), result.getFee());
        assertEquals(20, result.getTotalQuota());
        assertEquals(3, result.getBookedQuota());
        assertEquals(17, result.getAvailableQuota());
        assertEquals("OPEN", result.getStatus());
    }
}
