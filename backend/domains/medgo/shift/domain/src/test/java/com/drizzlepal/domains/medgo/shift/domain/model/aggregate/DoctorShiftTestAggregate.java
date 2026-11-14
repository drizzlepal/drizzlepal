package com.drizzlepal.domains.medgo.shift.domain.model.aggregate;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;
import com.drizzlepal.domains.medgo.shift.domain.exception.ShiftClosedExceptionDomainException;
import com.drizzlepal.domains.medgo.shift.domain.exception.ShiftQuotaExhaustedExceptionDomainException;
import com.drizzlepal.domains.medgo.shift.domain.model.enums.ShiftStatusDomainEnum;
import com.drizzlepal.domains.medgo.shift.domain.model.valueobject.DoctorShiftIdDomainValueObj;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DoctorShiftTestAggregate implements DomainAggregate {

    @Test
    void shouldConstructWithDefaults() {
        DoctorShiftDomainAggregate shift = new DoctorShiftDomainAggregate(
                new DoctorShiftIdDomainValueObj("shift-1"), "doctor-1", "dept-1", LocalDate.of(2026, 1, 15),
                SlotPeriodDomainEnum.MORNING, "08:00-12:00", new BigDecimal("50.00"), 20);
        TestIo.input("id", "shift-1");
        TestIo.output("status", shift.getStatus().name());
        TestIo.output("bookedQuota", shift.getBookedQuota());
        TestIo.output("availableQuota", shift.getAvailableQuota());
        assertEquals("doctor-1", shift.getDoctorId());
        assertEquals("dept-1", shift.getDeptId());
        assertEquals(LocalDate.of(2026, 1, 15), shift.getDate());
        assertEquals(SlotPeriodDomainEnum.MORNING, shift.getPeriod());
        assertEquals("08:00-12:00", shift.getTimeRange());
        assertEquals(new BigDecimal("50.00"), shift.getFee());
        assertEquals(20, shift.getTotalQuota());
        assertEquals(0, shift.getBookedQuota());
        assertEquals(20, shift.getAvailableQuota());
        assertEquals(ShiftStatusDomainEnum.OPEN, shift.getStatus());
    }

    @Test
    void shouldRejectInvalidConstructorArgs() {
        TestIo.input("doctorId", "   ");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class,
                () -> new DoctorShiftDomainAggregate(new DoctorShiftIdDomainValueObj("s"), "   ", "dept-1",
                        LocalDate.of(2026, 1, 15), SlotPeriodDomainEnum.MORNING, "08:00-12:00", new BigDecimal("50"), 20));
        assertThrows(IllegalArgumentException.class,
                () -> new DoctorShiftDomainAggregate(new DoctorShiftIdDomainValueObj("s"), "doctor-1", "   ",
                        LocalDate.of(2026, 1, 15), SlotPeriodDomainEnum.MORNING, "08:00-12:00", new BigDecimal("50"), 20));
        assertThrows(IllegalArgumentException.class,
                () -> new DoctorShiftDomainAggregate(new DoctorShiftIdDomainValueObj("s"), "doctor-1", "dept-1", null,
                        SlotPeriodDomainEnum.MORNING, "08:00-12:00", new BigDecimal("50"), 20));
        assertThrows(IllegalArgumentException.class,
                () -> new DoctorShiftDomainAggregate(new DoctorShiftIdDomainValueObj("s"), "doctor-1", "dept-1",
                        LocalDate.of(2026, 1, 15), null, "08:00-12:00", new BigDecimal("50"), 20));
        assertThrows(IllegalArgumentException.class,
                () -> new DoctorShiftDomainAggregate(new DoctorShiftIdDomainValueObj("s"), "doctor-1", "dept-1",
                        LocalDate.of(2026, 1, 15), SlotPeriodDomainEnum.MORNING, "08:00-12:00", null, 20));
        assertThrows(IllegalArgumentException.class,
                () -> new DoctorShiftDomainAggregate(new DoctorShiftIdDomainValueObj("s"), "doctor-1", "dept-1",
                        LocalDate.of(2026, 1, 15), SlotPeriodDomainEnum.MORNING, "08:00-12:00", new BigDecimal("-1"), 20));
    }

    @Test
    void shouldClampNegativeTotalQuotaToZero() {
        DoctorShiftDomainAggregate shift = new DoctorShiftDomainAggregate(
                new DoctorShiftIdDomainValueObj("shift-1"), "doctor-1", "dept-1", LocalDate.of(2026, 1, 15),
                SlotPeriodDomainEnum.MORNING, "08:00-12:00", new BigDecimal("50.00"), -5);
        TestIo.input("totalQuota", -5);
        TestIo.output("clamped", shift.getTotalQuota());
        assertEquals(0, shift.getTotalQuota());
    }

    @Test
    void shouldValidateBookableWhenOpenAndQuotaAvailable() {
        DoctorShiftDomainAggregate shift = new DoctorShiftDomainAggregate(
                new DoctorShiftIdDomainValueObj("shift-1"), "doctor-1", "dept-1", LocalDate.of(2026, 1, 15),
                SlotPeriodDomainEnum.MORNING, "08:00-12:00", new BigDecimal("50.00"), 20);
        shift.validateBookable();
        TestIo.output("bookable", true);
    }

    @Test
    void shouldThrowWhenNotOpenOrQuotaExhausted() {
        DoctorShiftDomainAggregate closed = new DoctorShiftDomainAggregate(
                new DoctorShiftIdDomainValueObj("shift-1"), "doctor-1", "dept-1", LocalDate.of(2026, 1, 15),
                SlotPeriodDomainEnum.MORNING, "08:00-12:00", new BigDecimal("50.00"), 20);
        closed.close();
        TestIo.input("status", "CLOSED");
        TestIo.output("exception", ShiftClosedExceptionDomainException.class.getSimpleName());
        assertThrows(ShiftClosedExceptionDomainException.class, closed::validateBookable);

        DoctorShiftDomainAggregate exhausted = new DoctorShiftDomainAggregate(
                new DoctorShiftIdDomainValueObj("shift-2"), "doctor-1", "dept-1", LocalDate.of(2026, 1, 15),
                SlotPeriodDomainEnum.MORNING, "08:00-12:00", new BigDecimal("50.00"), 0);
        TestIo.input("availableQuota", 0);
        TestIo.output("exception", ShiftQuotaExhaustedExceptionDomainException.class.getSimpleName());
        assertThrows(ShiftQuotaExhaustedExceptionDomainException.class, exhausted::validateBookable);
    }

    @Test
    void shouldBookAndRelease() {
        DoctorShiftDomainAggregate shift = new DoctorShiftDomainAggregate(
                new DoctorShiftIdDomainValueObj("shift-1"), "doctor-1", "dept-1", LocalDate.of(2026, 1, 15),
                SlotPeriodDomainEnum.MORNING, "08:00-12:00", new BigDecimal("50.00"), 2);
        shift.book();
        TestIo.output("bookedQuota", shift.getBookedQuota());
        TestIo.output("availableQuota", shift.getAvailableQuota());
        assertEquals(1, shift.getBookedQuota());
        assertEquals(1, shift.getAvailableQuota());
        shift.book();
        assertEquals(2, shift.getBookedQuota());
        assertEquals(0, shift.getAvailableQuota());
        shift.release();
        assertEquals(1, shift.getBookedQuota());
        shift.release();
        assertEquals(0, shift.getBookedQuota());
        // 不低于零
        shift.release();
        assertEquals(0, shift.getBookedQuota());
    }

    @Test
    void shouldCloseAndOpen() {
        DoctorShiftDomainAggregate shift = new DoctorShiftDomainAggregate(
                new DoctorShiftIdDomainValueObj("shift-1"), "doctor-1", "dept-1", LocalDate.of(2026, 1, 15),
                SlotPeriodDomainEnum.MORNING, "08:00-12:00", new BigDecimal("50.00"), 20);
        shift.close();
        TestIo.output("status", shift.getStatus().name());
        assertEquals(ShiftStatusDomainEnum.CLOSED, shift.getStatus());
        shift.open();
        assertEquals(ShiftStatusDomainEnum.OPEN, shift.getStatus());
    }

    @Test
    void shouldRestoreBookedQuotaAndStatus() {
        DoctorShiftDomainAggregate shift = new DoctorShiftDomainAggregate(
                new DoctorShiftIdDomainValueObj("shift-1"), "doctor-1", "dept-1", LocalDate.of(2026, 1, 15),
                SlotPeriodDomainEnum.MORNING, "08:00-12:00", new BigDecimal("50.00"), 20);
        shift.restore(-5, null);
        TestIo.output("bookedQuota", shift.getBookedQuota());
        TestIo.output("status", shift.getStatus().name());
        assertEquals(0, shift.getBookedQuota());
        assertEquals(ShiftStatusDomainEnum.OPEN, shift.getStatus());
        shift.restore(5, ShiftStatusDomainEnum.CLOSED);
        assertEquals(5, shift.getBookedQuota());
        assertEquals(ShiftStatusDomainEnum.CLOSED, shift.getStatus());
    }

    @Test
    void shouldUpdateInfoAndRejectInvalid() {
        DoctorShiftDomainAggregate shift = new DoctorShiftDomainAggregate(
                new DoctorShiftIdDomainValueObj("shift-1"), "doctor-1", "dept-1", LocalDate.of(2026, 1, 15),
                SlotPeriodDomainEnum.MORNING, "08:00-12:00", new BigDecimal("50.00"), 20);
        shift.updateInfo("09:00-13:00", new BigDecimal("60.00"), 30);
        TestIo.output("timeRange", shift.getTimeRange());
        TestIo.output("fee", shift.getFee());
        TestIo.output("totalQuota", shift.getTotalQuota());
        assertEquals("09:00-13:00", shift.getTimeRange());
        assertEquals(new BigDecimal("60.00"), shift.getFee());
        assertEquals(30, shift.getTotalQuota());
        assertThrows(IllegalArgumentException.class,
                () -> shift.updateInfo("t", new BigDecimal("-1"), 30));
        shift.book();
        shift.book();
        assertThrows(IllegalArgumentException.class,
                () -> shift.updateInfo("t", new BigDecimal("60.00"), 1));
    }

}
