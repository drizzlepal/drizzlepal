package com.drizzlepal.domains.medgo.shift.infrastructure.controller.request;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;

import static org.junit.jupiter.api.Assertions.*;

class ShiftGenerateInfraRequestTest {

    @Test
    void gettersAndSetters_shouldRoundTripAllFields() {
        ShiftGenerateInfraRequest request = new ShiftGenerateInfraRequest();
        String doctorId = "doctor-1";
        LocalDate startDate = LocalDate.of(2026, 8, 13);
        Integer days = 3;
        List<SlotPeriodDomainEnum> periods = List.of(SlotPeriodDomainEnum.MORNING, SlotPeriodDomainEnum.AFTERNOON);
        String timeRange = "08:00-12:00";
        BigDecimal fee = new BigDecimal("45.00");
        Integer totalQuota = 20;

        TestIo.input("doctorId", doctorId);
        TestIo.input("startDate", startDate);
        TestIo.input("days", days);
        TestIo.input("periods", periods);
        TestIo.input("timeRange", timeRange);
        TestIo.input("fee", fee);
        TestIo.input("totalQuota", totalQuota);
        request.setDoctorId(doctorId);
        request.setStartDate(startDate);
        request.setDays(days);
        request.setPeriods(periods);
        request.setTimeRange(timeRange);
        request.setFee(fee);
        request.setTotalQuota(totalQuota);

        TestIo.output("doctorId", request.getDoctorId());
        TestIo.output("startDate", request.getStartDate());
        TestIo.output("days", request.getDays());
        TestIo.output("periods", request.getPeriods());
        TestIo.output("timeRange", request.getTimeRange());
        TestIo.output("fee", request.getFee());
        TestIo.output("totalQuota", request.getTotalQuota());

        assertEquals(doctorId, request.getDoctorId());
        assertEquals(startDate, request.getStartDate());
        assertEquals(days, request.getDays());
        assertEquals(periods, request.getPeriods());
        assertEquals(timeRange, request.getTimeRange());
        assertEquals(fee, request.getFee());
        assertEquals(totalQuota, request.getTotalQuota());
    }

    @Test
    void getters_shouldReturnNullWhenNotSet() {
        ShiftGenerateInfraRequest request = new ShiftGenerateInfraRequest();

        TestIo.input("doctorId", "unset");
        TestIo.output("doctorId", request.getDoctorId());
        TestIo.output("periods", request.getPeriods());

        assertNull(request.getDoctorId());
        assertNull(request.getStartDate());
        assertNull(request.getDays());
        assertNull(request.getPeriods());
        assertNull(request.getTimeRange());
        assertNull(request.getFee());
        assertNull(request.getTotalQuota());
    }
}
