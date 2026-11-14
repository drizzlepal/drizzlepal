package com.drizzlepal.domains.medgo.shared.domain.model.valueobject;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ShiftBookingInfoDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnGetters() {
        ShiftBookingInfoDomainValueObj info = new ShiftBookingInfoDomainValueObj(
                "shift-1", "doctor-1", "张三", "主治医师",
                "dept-1", "心内科", LocalDate.of(2026, 1, 15), SlotPeriodDomainEnum.MORNING,
                "08:00-12:00", new BigDecimal("50.00"), 20, 5, "可用");
        TestIo.input("shiftId", info.getShiftId());
        TestIo.output("doctorName", info.getDoctorName());
        assertEquals("shift-1", info.getShiftId());
        assertEquals("doctor-1", info.getDoctorId());
        assertEquals("张三", info.getDoctorName());
        assertEquals("主治医师", info.getDoctorTitle());
        assertEquals("dept-1", info.getDeptId());
        assertEquals("心内科", info.getDeptName());
        assertEquals(LocalDate.of(2026, 1, 15), info.getDate());
        assertEquals(SlotPeriodDomainEnum.MORNING, info.getPeriod());
        assertEquals("08:00-12:00", info.getTimeRange());
        assertEquals(new BigDecimal("50.00"), info.getFee());
        assertEquals(20, info.getTotalQuota());
        assertEquals(5, info.getBookedQuota());
        assertEquals("可用", info.getStatus());
    }

    @Test
    void shouldConstructWithZeroQuotaAndNightPeriod() {
        ShiftBookingInfoDomainValueObj info = new ShiftBookingInfoDomainValueObj(
                "shift-2", "doctor-2", "李四", "副主任医师",
                "dept-2", "外科", LocalDate.of(2026, 1, 16), SlotPeriodDomainEnum.NIGHT,
                "18:00-22:00", new BigDecimal("80.00"), 0, 0, "已满");
        TestIo.input("shiftId", "shift-2");
        TestIo.output("totalQuota", info.getTotalQuota());
        assertEquals(0, info.getTotalQuota());
        assertEquals(0, info.getBookedQuota());
        assertEquals(SlotPeriodDomainEnum.NIGHT, info.getPeriod());
        assertEquals("已满", info.getStatus());
    }

}
