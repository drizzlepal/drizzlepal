package com.drizzlepal.domains.medgo.staffing.application.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.staffing.application.dto.CreateDepartmentAppDto;
import com.drizzlepal.domains.medgo.staffing.application.dto.CreateDoctorAppDto;
import com.drizzlepal.domains.medgo.staffing.application.dto.DepartmentAppDto;
import com.drizzlepal.domains.medgo.staffing.application.dto.DoctorAppDto;
import com.drizzlepal.domains.medgo.staffing.application.dto.UpdateDepartmentAppDto;
import com.drizzlepal.domains.medgo.staffing.application.dto.UpdateDoctorAppDto;
import com.drizzlepal.domains.medgo.staffing.application.exception.DepartmentNameExistsAppException;
import com.drizzlepal.domains.medgo.staffing.domain.exception.DepartmentNotFoundExceptionDomainException;
import com.drizzlepal.domains.medgo.shared.domain.exception.DoctorNotFoundDomainException;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.DepartmentDomainAggregate;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.DoctorDomainAggregate;
import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitleDomainEnum;
import com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DepartmentIdDomainValueObj;
import com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DoctorIdDomainValueObj;
import com.drizzlepal.domains.medgo.staffing.domain.repository.DepartmentRepositoryDomainRepository;
import com.drizzlepal.domains.medgo.staffing.domain.repository.DoctorRepositoryDomainRepository;
import com.drizzlepal.domains.medgo.staffing.domain.repository.StaffingRepositoryDomainRepository;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class StaffingAdminAppServiceImplTestDomainService {

    @Test
    void shouldCreateDepartmentAndRejectDuplicate() {
        DepartmentRepositoryDomainRepository deptRepo = mock(DepartmentRepositoryDomainRepository.class);
        DoctorRepositoryDomainRepository doctorRepo = mock(DoctorRepositoryDomainRepository.class);
        StaffingRepositoryDomainRepository staffingRepo = mock(StaffingRepositoryDomainRepository.class);
        com.drizzlepal.domains.medgo.staffing.application.assembler.DepartmentAppAssembler deptAssembler =
                new com.drizzlepal.domains.medgo.staffing.application.assembler.DepartmentAppAssembler();
        com.drizzlepal.domains.medgo.staffing.application.assembler.DoctorAppAssembler doctorAssembler =
                new com.drizzlepal.domains.medgo.staffing.application.assembler.DoctorAppAssembler();
        DomainLogger logger = mock(DomainLogger.class);
        StaffingAdminAppServiceImpl service = new StaffingAdminAppServiceImpl(deptRepo, doctorRepo, staffingRepo,
                deptAssembler, doctorAssembler, logger);
        when(deptRepo.existsByNameAndIdNot("心内科", null)).thenReturn(false);
        DepartmentDomainAggregate saved = new DepartmentDomainAggregate(
                new DepartmentIdDomainValueObj("dept-1"), "心内科", "心内", "心血管内科", 1);
        when(deptRepo.save(any())).thenReturn(saved);
        CreateDepartmentAppDto cmd = new CreateDepartmentAppDto("心内科", "心内", "心血管内科", 1);
        TestIo.input("name", "心内科");
        TestIo.output("resultName", service.createDepartment(cmd).getName());
        assertEquals("心内科", service.createDepartment(cmd).getName());
        when(deptRepo.existsByNameAndIdNot("心内科", null)).thenReturn(true);
        TestIo.input("name", "心内科");
        TestIo.output("exception", DepartmentNameExistsAppException.class.getSimpleName());
        assertThrows(DepartmentNameExistsAppException.class, () -> service.createDepartment(cmd));
    }

    @Test
    void shouldUpdateDepartmentAndThrowNotFound() {
        DepartmentRepositoryDomainRepository deptRepo = mock(DepartmentRepositoryDomainRepository.class);
        DoctorRepositoryDomainRepository doctorRepo = mock(DoctorRepositoryDomainRepository.class);
        StaffingRepositoryDomainRepository staffingRepo = mock(StaffingRepositoryDomainRepository.class);
        com.drizzlepal.domains.medgo.staffing.application.assembler.DepartmentAppAssembler deptAssembler =
                new com.drizzlepal.domains.medgo.staffing.application.assembler.DepartmentAppAssembler();
        com.drizzlepal.domains.medgo.staffing.application.assembler.DoctorAppAssembler doctorAssembler =
                new com.drizzlepal.domains.medgo.staffing.application.assembler.DoctorAppAssembler();
        DomainLogger logger = mock(DomainLogger.class);
        StaffingAdminAppServiceImpl service = new StaffingAdminAppServiceImpl(deptRepo, doctorRepo, staffingRepo,
                deptAssembler, doctorAssembler, logger);
        DepartmentDomainAggregate dept = new DepartmentDomainAggregate(
                new DepartmentIdDomainValueObj("dept-1"), "心内科", "心内", "心血管内科", 1);
        when(deptRepo.findById(new DepartmentIdDomainValueObj("dept-1"))).thenReturn(Optional.of(dept));
        when(deptRepo.existsByNameAndIdNot("心内科二", "dept-1")).thenReturn(false);
        when(deptRepo.save(any())).thenReturn(dept);
        UpdateDepartmentAppDto cmd = new UpdateDepartmentAppDto("dept-1", "心内科二", "心二", "新简介", 5);
        TestIo.input("id", "dept-1");
        TestIo.output("name", service.updateDepartment(cmd).getName());
        assertEquals("心内科二", service.updateDepartment(cmd).getName());
        when(deptRepo.findById(new DepartmentIdDomainValueObj("dept-9"))).thenReturn(Optional.empty());
        UpdateDepartmentAppDto cmd9 = new UpdateDepartmentAppDto("dept-9", "心内科", null, null, 1);
        TestIo.input("id", "dept-9");
        TestIo.output("exception", DepartmentNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(DepartmentNotFoundExceptionDomainException.class, () -> service.updateDepartment(cmd9));
    }

    @Test
    void shouldCreateDoctorAndRejectDeptNotFound() {
        DepartmentRepositoryDomainRepository deptRepo = mock(DepartmentRepositoryDomainRepository.class);
        DoctorRepositoryDomainRepository doctorRepo = mock(DoctorRepositoryDomainRepository.class);
        StaffingRepositoryDomainRepository staffingRepo = mock(StaffingRepositoryDomainRepository.class);
        com.drizzlepal.domains.medgo.staffing.application.assembler.DepartmentAppAssembler deptAssembler =
                new com.drizzlepal.domains.medgo.staffing.application.assembler.DepartmentAppAssembler();
        com.drizzlepal.domains.medgo.staffing.application.assembler.DoctorAppAssembler doctorAssembler =
                new com.drizzlepal.domains.medgo.staffing.application.assembler.DoctorAppAssembler();
        DomainLogger logger = mock(DomainLogger.class);
        StaffingAdminAppServiceImpl service = new StaffingAdminAppServiceImpl(deptRepo, doctorRepo, staffingRepo,
                deptAssembler, doctorAssembler, logger);
        when(deptRepo.findById(new DepartmentIdDomainValueObj("dept-1"))).thenReturn(Optional.of(
                new DepartmentDomainAggregate(new DepartmentIdDomainValueObj("dept-1"), "心内科", "心内", "心血管内科", 1)));
        when(doctorRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        CreateDoctorAppDto cmd = new CreateDoctorAppDto("dept-1", "张三", DoctorTitleDomainEnum.CHIEF,
                List.of("心内科"), "擅长", "avatar.jpg", true, "studio-1");
        TestIo.input("deptId", "dept-1");
        TestIo.output("name", service.createDoctor(cmd).getName());
        assertEquals("张三", service.createDoctor(cmd).getName());
        when(deptRepo.findById(new DepartmentIdDomainValueObj("dept-9"))).thenReturn(Optional.empty());
        CreateDoctorAppDto cmd9 = new CreateDoctorAppDto("dept-9", "张三", DoctorTitleDomainEnum.CHIEF,
                null, null, null, true, null);
        TestIo.input("deptId", "dept-9");
        TestIo.output("exception", DepartmentNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(DepartmentNotFoundExceptionDomainException.class, () -> service.createDoctor(cmd9));
    }

    @Test
    void shouldUpdateDoctorAndSetAcceptingAndDelete() {
        DepartmentRepositoryDomainRepository deptRepo = mock(DepartmentRepositoryDomainRepository.class);
        DoctorRepositoryDomainRepository doctorRepo = mock(DoctorRepositoryDomainRepository.class);
        StaffingRepositoryDomainRepository staffingRepo = mock(StaffingRepositoryDomainRepository.class);
        com.drizzlepal.domains.medgo.staffing.application.assembler.DepartmentAppAssembler deptAssembler =
                new com.drizzlepal.domains.medgo.staffing.application.assembler.DepartmentAppAssembler();
        com.drizzlepal.domains.medgo.staffing.application.assembler.DoctorAppAssembler doctorAssembler =
                new com.drizzlepal.domains.medgo.staffing.application.assembler.DoctorAppAssembler();
        DomainLogger logger = mock(DomainLogger.class);
        StaffingAdminAppServiceImpl service = new StaffingAdminAppServiceImpl(deptRepo, doctorRepo, staffingRepo,
                deptAssembler, doctorAssembler, logger);
        DoctorDomainAggregate doctor = new DoctorDomainAggregate(
                new DoctorIdDomainValueObj("doctor-1"), "dept-1", "张三", DoctorTitleDomainEnum.CHIEF,
                List.of("心内科"), "擅长", "avatar.jpg", true, "studio-1");
        when(doctorRepo.findById(new DoctorIdDomainValueObj("doctor-1"))).thenReturn(Optional.of(doctor));
        when(deptRepo.findById(new DepartmentIdDomainValueObj("dept-1"))).thenReturn(Optional.of(
                new DepartmentDomainAggregate(new DepartmentIdDomainValueObj("dept-1"), "心内科", "心内", "心血管内科", 1)));
        when(doctorRepo.save(any())).thenReturn(doctor);
        UpdateDoctorAppDto cmd = new UpdateDoctorAppDto("doctor-1", "dept-1", "张三主任",
                DoctorTitleDomainEnum.ASSOCIATE_CHIEF, List.of("心内科", "介入"), "新简介",
                "avatar2.jpg", false, "studio-2");
        TestIo.input("id", "doctor-1");
        TestIo.output("name", service.updateDoctor(cmd).getName());
        assertEquals("张三主任", service.updateDoctor(cmd).getName());
        assertFalse(service.updateDoctor(cmd).isAccepting());
        service.setDoctorAccepting("doctor-1", true);
        assertTrue(doctor.isAccepting());
        service.deleteDoctor("doctor-1");
        verify(doctorRepo).deleteById(new DoctorIdDomainValueObj("doctor-1"));
        when(doctorRepo.findById(new DoctorIdDomainValueObj("doctor-9"))).thenReturn(Optional.empty());
        TestIo.input("id", "doctor-9");
        TestIo.output("exception", DoctorNotFoundDomainException.class.getSimpleName());
        assertThrows(DoctorNotFoundDomainException.class, () -> service.deleteDoctor("doctor-9"));
    }

    @Test
    void shouldListDepartmentsAndDoctors() {
        DepartmentRepositoryDomainRepository deptRepo = mock(DepartmentRepositoryDomainRepository.class);
        DoctorRepositoryDomainRepository doctorRepo = mock(DoctorRepositoryDomainRepository.class);
        StaffingRepositoryDomainRepository staffingRepo = mock(StaffingRepositoryDomainRepository.class);
        com.drizzlepal.domains.medgo.staffing.application.assembler.DepartmentAppAssembler deptAssembler =
                new com.drizzlepal.domains.medgo.staffing.application.assembler.DepartmentAppAssembler();
        com.drizzlepal.domains.medgo.staffing.application.assembler.DoctorAppAssembler doctorAssembler =
                new com.drizzlepal.domains.medgo.staffing.application.assembler.DoctorAppAssembler();
        DomainLogger logger = mock(DomainLogger.class);
        StaffingAdminAppServiceImpl service = new StaffingAdminAppServiceImpl(deptRepo, doctorRepo, staffingRepo,
                deptAssembler, doctorAssembler, logger);
        when(staffingRepo.listDepartments(1, 10)).thenReturn(new PageResult<>(List.of(), 0, 1, 10));
        TestIo.output("deptTotal", service.listDepartments(1, 10).getTotal());
        assertEquals(0, service.listDepartments(1, 10).getTotal());
        when(staffingRepo.listDoctors("dept-1", null, null, 1, 10))
                .thenReturn(new PageResult<>(List.of(), 0, 1, 10));
        TestIo.output("doctorTotal", service.listDoctors("dept-1", null, null, 1, 10).getTotal());
        assertEquals(0, service.listDoctors("dept-1", null, null, 1, 10).getTotal());
    }

}
