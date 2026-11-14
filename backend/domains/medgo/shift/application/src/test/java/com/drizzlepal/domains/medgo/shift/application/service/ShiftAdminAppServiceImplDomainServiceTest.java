package com.drizzlepal.domains.medgo.shift.application.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.shift.application.dto.GenerateShiftAppDto;
import com.drizzlepal.domains.medgo.shift.application.dto.ShiftAppDto;
import com.drizzlepal.domains.medgo.shift.application.dto.UpdateShiftAppDto;
import com.drizzlepal.domains.medgo.shift.domain.exception.ShiftNotFoundExceptionDomainException;
import com.drizzlepal.domains.medgo.shift.domain.model.enums.ShiftStatusDomainEnum;
import com.drizzlepal.domains.medgo.shift.domain.model.valueobject.DoctorShiftIdDomainValueObj;
import com.drizzlepal.domains.medgo.shift.domain.repository.DoctorShiftRepositoryDomainRepository;
import com.drizzlepal.domains.medgo.shift.domain.port.StaffingQueryPortDomainPort;
import com.drizzlepal.domains.medgo.shared.domain.exception.DoctorNotFoundDomainException;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;
import com.drizzlepal.domains.medgo.shared.domain.model.valueobject.StaffingDoctorInfoDomainValueObj;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ShiftAdminAppServiceImplDomainServiceTest {

    @Test
    void shouldGenerateShiftsAndSkipExisting() {
        DoctorShiftRepositoryDomainRepository repo = mock(DoctorShiftRepositoryDomainRepository.class);
        StaffingQueryPortDomainPort staffing = mock(StaffingQueryPortDomainPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        ShiftAdminAppServiceImpl service = new ShiftAdminAppServiceImpl(repo, staffing, logger);
        StaffingDoctorInfoDomainValueObj info = new StaffingDoctorInfoDomainValueObj(
                "doctor-1", "dept-1", "心内科", "张三", "主治医师", "擅长", true);
        when(staffing.findDoctor("doctor-1")).thenReturn(Optional.of(info));
        when(repo.existsByDoctorIdAndDateAndPeriod(anyString(), any(), any())).thenReturn(false);
        when(repo.existsByDoctorIdAndDateAndPeriod("doctor-1", LocalDate.of(2026, 1, 15), SlotPeriodDomainEnum.MORNING)).thenReturn(true);
        when(repo.existsByDoctorIdAndDateAndPeriod("doctor-1", LocalDate.of(2026, 1, 15), SlotPeriodDomainEnum.AFTERNOON)).thenReturn(false);
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        GenerateShiftAppDto cmd = new GenerateShiftAppDto("doctor-1", LocalDate.of(2026, 1, 15), 2,
                List.of(SlotPeriodDomainEnum.MORNING, SlotPeriodDomainEnum.AFTERNOON), "08:00-12:00", new java.math.BigDecimal("50.00"), 20);
        TestIo.input("doctorId", "doctor-1");
        TestIo.input("days", 2);
        TestIo.output("created", service.generate(cmd));
        assertEquals(3, service.generate(cmd));
    }

    @Test
    void shouldThrowWhenDoctorNotFound() {
        DoctorShiftRepositoryDomainRepository repo = mock(DoctorShiftRepositoryDomainRepository.class);
        StaffingQueryPortDomainPort staffing = mock(StaffingQueryPortDomainPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        ShiftAdminAppServiceImpl service = new ShiftAdminAppServiceImpl(repo, staffing, logger);
        when(staffing.findDoctor("doctor-9")).thenReturn(Optional.empty());
        GenerateShiftAppDto cmd = new GenerateShiftAppDto("doctor-9", LocalDate.of(2026, 1, 15), 1,
                List.of(SlotPeriodDomainEnum.MORNING, SlotPeriodDomainEnum.AFTERNOON), "08:00-12:00", new java.math.BigDecimal("50.00"), 20);
        TestIo.input("doctorId", "doctor-9");
        TestIo.output("exception", DoctorNotFoundDomainException.class.getSimpleName());
        assertThrows(DoctorNotFoundDomainException.class, () -> service.generate(cmd));
    }

    @Test
    void shouldPageShifts() {
        DoctorShiftRepositoryDomainRepository repo = mock(DoctorShiftRepositoryDomainRepository.class);
        StaffingQueryPortDomainPort staffing = mock(StaffingQueryPortDomainPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        ShiftAdminAppServiceImpl service = new ShiftAdminAppServiceImpl(repo, staffing, logger);
        when(repo.page(anyString(), anyString(), any(), any(), anyInt(), anyInt()))
                .thenReturn(new PageResult<>(List.of(), 0, 1, 10));
        TestIo.input("doctorId", "doctor-1");
        TestIo.output("total", service.page("doctor-1", "dept-1", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31), 1, 10).getTotal());
        assertEquals(0, service.page("doctor-1", "dept-1", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31), 1, 10).getTotal());
    }

    @Test
    void shouldUpdateAndCloseAndOpen() {
        DoctorShiftRepositoryDomainRepository repo = mock(DoctorShiftRepositoryDomainRepository.class);
        StaffingQueryPortDomainPort staffing = mock(StaffingQueryPortDomainPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        ShiftAdminAppServiceImpl service = new ShiftAdminAppServiceImpl(repo, staffing, logger);
        com.drizzlepal.domains.medgo.shift.domain.model.aggregate.DoctorShiftDomainAggregate shift =
                new com.drizzlepal.domains.medgo.shift.domain.model.aggregate.DoctorShiftDomainAggregate(
                        new DoctorShiftIdDomainValueObj("shift-1"), "doctor-1", "dept-1", LocalDate.of(2026, 1, 15),
                        SlotPeriodDomainEnum.MORNING, "08:00-12:00", new java.math.BigDecimal("50.00"), 20);
        when(repo.findById(new DoctorShiftIdDomainValueObj("shift-1"))).thenReturn(Optional.of(shift));
        when(repo.save(any())).thenReturn(shift);
        when(staffing.findDoctor(anyString())).thenReturn(Optional.of(new StaffingDoctorInfoDomainValueObj(
                "doctor-1", "dept-1", "心内科", "张三", "主治医师", "擅长", true)));
        TestIo.input("shiftId", "shift-1");
        TestIo.output("status", service.update(new UpdateShiftAppDto("shift-1", "09:00-13:00", new java.math.BigDecimal("60.00"), 30)).getStatus());
        assertEquals(com.drizzlepal.domains.medgo.shift.domain.model.enums.ShiftStatusDomainEnum.OPEN.name(), service.update(new UpdateShiftAppDto("shift-1", "09:00-13:00", new java.math.BigDecimal("60.00"), 30)).getStatus());
        TestIo.output("closed", service.close("shift-1").getStatus());
        assertEquals(com.drizzlepal.domains.medgo.shift.domain.model.enums.ShiftStatusDomainEnum.CLOSED.name(), service.close("shift-1").getStatus());
        TestIo.output("opened", service.open("shift-1").getStatus());
        assertEquals(com.drizzlepal.domains.medgo.shift.domain.model.enums.ShiftStatusDomainEnum.OPEN.name(), service.open("shift-1").getStatus());
    }

    @Test
    void shouldThrowWhenShiftNotFound() {
        DoctorShiftRepositoryDomainRepository repo = mock(DoctorShiftRepositoryDomainRepository.class);
        StaffingQueryPortDomainPort staffing = mock(StaffingQueryPortDomainPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        ShiftAdminAppServiceImpl service = new ShiftAdminAppServiceImpl(repo, staffing, logger);
        when(repo.findById(new DoctorShiftIdDomainValueObj("shift-9"))).thenReturn(Optional.empty());
        TestIo.input("shiftId", "shift-9");
        TestIo.output("exception", ShiftNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(ShiftNotFoundExceptionDomainException.class, () -> service.update(new UpdateShiftAppDto("shift-9", "09:00-13:00", new java.math.BigDecimal("60.00"), 30)));
        assertThrows(ShiftNotFoundExceptionDomainException.class, () -> service.close("shift-9"));
        assertThrows(ShiftNotFoundExceptionDomainException.class, () -> service.open("shift-9"));
    }

}
