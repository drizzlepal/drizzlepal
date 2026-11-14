package com.drizzlepal.domains.medgo.shift.infrastructure.api;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.medgo.shift.api.result.ShiftBookingInfoRpcApiResult;
import com.drizzlepal.domains.medgo.shift.domain.model.aggregate.DoctorShiftDomainAggregate;
import com.drizzlepal.domains.medgo.shift.domain.model.enums.ShiftStatusDomainEnum;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;
import com.drizzlepal.domains.medgo.shift.domain.model.valueobject.DoctorShiftIdDomainValueObj;
import com.drizzlepal.domains.medgo.shift.domain.port.StaffingQueryPortDomainPort;
import com.drizzlepal.domains.medgo.shift.domain.repository.DoctorShiftRepositoryDomainRepository;
import com.drizzlepal.domains.medgo.shared.domain.model.valueobject.StaffingDoctorInfoDomainValueObj;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ShiftBookingInfraApiTest {

    private static final String SHIFT_ID = "shift-1";
    private static final String DOCTOR_ID = "doctor-1";
    private static final String DEPT_ID = "dept-1";

    private DoctorShiftDomainAggregate newOpenAggregate() {
        DoctorShiftDomainAggregate shift = new DoctorShiftDomainAggregate(
                new DoctorShiftIdDomainValueObj(SHIFT_ID), DOCTOR_ID, DEPT_ID,
                LocalDate.of(2026, 8, 13), SlotPeriodDomainEnum.MORNING, "08:00-12:00", new BigDecimal("45.00"), 20);
        shift.restore(3, ShiftStatusDomainEnum.OPEN);
        return shift;
    }

    private DoctorShiftDomainAggregate newClosedAggregate() {
        DoctorShiftDomainAggregate shift = new DoctorShiftDomainAggregate(
                new DoctorShiftIdDomainValueObj(SHIFT_ID), DOCTOR_ID, DEPT_ID,
                LocalDate.of(2026, 8, 13), SlotPeriodDomainEnum.MORNING, "08:00-12:00", new BigDecimal("45.00"), 20);
        shift.restore(3, ShiftStatusDomainEnum.CLOSED);
        return shift;
    }

    @Test
    void findByShiftId_shouldMapToResult() {
        DoctorShiftRepositoryDomainRepository repository = mock(DoctorShiftRepositoryDomainRepository.class);
        StaffingQueryPortDomainPort staffingQueryPort = mock(StaffingQueryPortDomainPort.class);
        ShiftBookingInfraApi api = new ShiftBookingInfraApi(repository, staffingQueryPort);
        when(repository.findById(new DoctorShiftIdDomainValueObj(SHIFT_ID))).thenReturn(Optional.of(newOpenAggregate()));
        StaffingDoctorInfoDomainValueObj doctorInfo = new StaffingDoctorInfoDomainValueObj(DOCTOR_ID, DEPT_ID, "内科",
                "张三", "主任医师", "擅长普通内科", true);
        when(staffingQueryPort.findDoctor(DOCTOR_ID)).thenReturn(Optional.of(doctorInfo));
        when(staffingQueryPort.findDepartmentName(DEPT_ID)).thenReturn(Optional.of("内科"));

        TestIo.input("shiftId", SHIFT_ID);
        ShiftBookingInfoRpcApiResult result = api.findByShiftId(SHIFT_ID);
        TestIo.output("doctorName", result.getDoctorName());

        assertNotNull(result);
        assertEquals(SHIFT_ID, result.getShiftId());
        assertEquals(DOCTOR_ID, result.getDoctorId());
        assertEquals("张三", result.getDoctorName());
        assertEquals("主任医师", result.getDoctorTitle());
        assertEquals(DEPT_ID, result.getDeptId());
        assertEquals("内科", result.getDeptName());
        assertEquals(LocalDate.of(2026, 8, 13), result.getDate());
        assertEquals("08:00-12:00", result.getTimeRange());
        assertEquals(new BigDecimal("45.00"), result.getFee());
        assertEquals(20, result.getTotalQuota());
        assertEquals(3, result.getBookedQuota());
        assertEquals("OPEN", result.getStatus());
    }

    @Test
    void findByShiftId_shouldAllowMissingDoctorAndDepartment() {
        DoctorShiftRepositoryDomainRepository repository = mock(DoctorShiftRepositoryDomainRepository.class);
        StaffingQueryPortDomainPort staffingQueryPort = mock(StaffingQueryPortDomainPort.class);
        ShiftBookingInfraApi api = new ShiftBookingInfraApi(repository, staffingQueryPort);
        when(repository.findById(new DoctorShiftIdDomainValueObj(SHIFT_ID))).thenReturn(Optional.of(newOpenAggregate()));
        when(staffingQueryPort.findDoctor(DOCTOR_ID)).thenReturn(Optional.empty());
        when(staffingQueryPort.findDepartmentName(DEPT_ID)).thenReturn(Optional.empty());

        TestIo.input("shiftId", SHIFT_ID);
        ShiftBookingInfoRpcApiResult result = api.findByShiftId(SHIFT_ID);
        TestIo.output("doctorName", result.getDoctorName());
        TestIo.output("deptName", result.getDeptName());

        assertNotNull(result);
        assertEquals(SHIFT_ID, result.getShiftId());
        assertNull(result.getDoctorName());
        assertNull(result.getDoctorTitle());
        assertNull(result.getDeptName());
        assertEquals("OPEN", result.getStatus());
    }

    @Test
    void findByShiftId_shouldThrowWhenNotFound() {
        DoctorShiftRepositoryDomainRepository repository = mock(DoctorShiftRepositoryDomainRepository.class);
        StaffingQueryPortDomainPort staffingQueryPort = mock(StaffingQueryPortDomainPort.class);
        ShiftBookingInfraApi api = new ShiftBookingInfraApi(repository, staffingQueryPort);
        when(repository.findById(new DoctorShiftIdDomainValueObj(SHIFT_ID))).thenReturn(Optional.empty());

        TestIo.input("shiftId", SHIFT_ID);
        TestIo.output("thrown", "ShiftNotFoundException");
        assertThrows(com.drizzlepal.domains.medgo.shift.domain.exception.ShiftNotFoundExceptionDomainException.class,
                () -> api.findByShiftId(SHIFT_ID));
    }

    @Test
    void tryOccupy_shouldReturnWhenSucceeded() {
        DoctorShiftRepositoryDomainRepository repository = mock(DoctorShiftRepositoryDomainRepository.class);
        StaffingQueryPortDomainPort staffingQueryPort = mock(StaffingQueryPortDomainPort.class);
        ShiftBookingInfraApi api = new ShiftBookingInfraApi(repository, staffingQueryPort);
        when(repository.tryOccupy(SHIFT_ID)).thenReturn(true);

        TestIo.input("shiftId", SHIFT_ID);
        api.tryOccupy(SHIFT_ID);
        TestIo.output("occupied", Boolean.TRUE);
    }

    @Test
    void tryOccupy_shouldThrowClosedWhenStatusIsClosed() {
        DoctorShiftRepositoryDomainRepository repository = mock(DoctorShiftRepositoryDomainRepository.class);
        StaffingQueryPortDomainPort staffingQueryPort = mock(StaffingQueryPortDomainPort.class);
        ShiftBookingInfraApi api = new ShiftBookingInfraApi(repository, staffingQueryPort);
        when(repository.tryOccupy(SHIFT_ID)).thenReturn(false);
        when(repository.findById(new DoctorShiftIdDomainValueObj(SHIFT_ID))).thenReturn(Optional.of(newClosedAggregate()));

        TestIo.input("shiftId", SHIFT_ID);
        TestIo.output("thrown", "ShiftClosedException");
        assertThrows(com.drizzlepal.domains.medgo.shift.domain.exception.ShiftClosedExceptionDomainException.class,
                () -> api.tryOccupy(SHIFT_ID));
    }

    @Test
    void tryOccupy_shouldThrowQuotaExhaustedWhenStatusIsOpen() {
        DoctorShiftRepositoryDomainRepository repository = mock(DoctorShiftRepositoryDomainRepository.class);
        StaffingQueryPortDomainPort staffingQueryPort = mock(StaffingQueryPortDomainPort.class);
        ShiftBookingInfraApi api = new ShiftBookingInfraApi(repository, staffingQueryPort);
        when(repository.tryOccupy(SHIFT_ID)).thenReturn(false);
        when(repository.findById(new DoctorShiftIdDomainValueObj(SHIFT_ID))).thenReturn(Optional.of(newOpenAggregate()));

        TestIo.input("shiftId", SHIFT_ID);
        TestIo.output("thrown", "ShiftQuotaExhaustedException");
        assertThrows(com.drizzlepal.domains.medgo.shift.domain.exception.ShiftQuotaExhaustedExceptionDomainException.class,
                () -> api.tryOccupy(SHIFT_ID));
    }

    @Test
    void release_shouldDelegateToRepository() {
        DoctorShiftRepositoryDomainRepository repository = mock(DoctorShiftRepositoryDomainRepository.class);
        StaffingQueryPortDomainPort staffingQueryPort = mock(StaffingQueryPortDomainPort.class);
        ShiftBookingInfraApi api = new ShiftBookingInfraApi(repository, staffingQueryPort);

        TestIo.input("shiftId", SHIFT_ID);
        api.release(SHIFT_ID);
        TestIo.output("released", Boolean.TRUE);

        verify(repository).release(SHIFT_ID);
    }

}
