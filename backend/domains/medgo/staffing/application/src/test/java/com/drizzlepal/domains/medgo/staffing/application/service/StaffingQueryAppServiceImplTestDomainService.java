package com.drizzlepal.domains.medgo.staffing.application.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.staffing.application.dto.DoctorAppDto;
import com.drizzlepal.domains.medgo.staffing.application.dto.DepartmentAppDto;
import com.drizzlepal.domains.medgo.staffing.application.assembler.DepartmentAppAssembler;
import com.drizzlepal.domains.medgo.staffing.application.assembler.DoctorAppAssembler;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.DepartmentDomainAggregate;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.DoctorDomainAggregate;
import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitleDomainEnum;
import com.drizzlepal.domains.medgo.staffing.domain.repository.DepartmentRepositoryDomainRepository;
import com.drizzlepal.domains.medgo.staffing.domain.repository.StaffingRepositoryDomainRepository;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class StaffingQueryAppServiceImplTestDomainService {

    @Test
    void shouldListDepartmentsAndDoctorsAndGetDoctorAndDepartmentName() {
        StaffingRepositoryDomainRepository staffingRepo = mock(StaffingRepositoryDomainRepository.class);
        DepartmentRepositoryDomainRepository deptRepo = mock(DepartmentRepositoryDomainRepository.class);
        com.drizzlepal.domains.medgo.staffing.application.assembler.DepartmentAppAssembler deptAssembler =
                new com.drizzlepal.domains.medgo.staffing.application.assembler.DepartmentAppAssembler();
        com.drizzlepal.domains.medgo.staffing.application.assembler.DoctorAppAssembler doctorAssembler =
                new com.drizzlepal.domains.medgo.staffing.application.assembler.DoctorAppAssembler();
        DomainLogger logger = mock(DomainLogger.class);
        StaffingQueryAppServiceImpl service = new StaffingQueryAppServiceImpl(staffingRepo, deptAssembler,
                doctorAssembler, deptRepo);
        DepartmentDomainAggregate dept = new DepartmentDomainAggregate(
                new com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DepartmentIdDomainValueObj("dept-1"),
                "心内科", "心内", "心血管内科", 1);
        when(staffingRepo.listDepartments(1, 10)).thenReturn(new PageResult<>(List.of(dept), 1, 1, 10));
        TestIo.output("deptTotal", service.listDepartments(1, 10).getTotal());
        assertEquals(1, service.listDepartments(1, 10).getTotal());
        DoctorDomainAggregate doctor = new DoctorDomainAggregate(
                new com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DoctorIdDomainValueObj("doctor-1"),
                "dept-1", "张三", DoctorTitleDomainEnum.CHIEF, List.of("心内科"), "擅长", "avatar.jpg", true, "studio-1");
        when(staffingRepo.listDoctors("dept-1", null, null, 1, 10))
                .thenReturn(new PageResult<>(List.of(doctor), 1, 1, 10));
        when(deptRepo.listByIds(Set.of("dept-1"))).thenReturn(List.of(dept));
        TestIo.output("doctorTotal", service.listDoctors("dept-1", null, null, 1, 10).getTotal());
        assertEquals(1, service.listDoctors("dept-1", null, null, 1, 10).getTotal());
        when(staffingRepo.getDoctor("doctor-1")).thenReturn(doctor);
        when(staffingRepo.getDepartmentName("dept-1")).thenReturn(Optional.of("心内科"));
        DoctorAppDto doctorDto = service.getDoctor("doctor-1");
        TestIo.output("doctorName", doctorDto.getName());
        assertEquals("张三", doctorDto.getName());
        assertEquals("心内科", doctorDto.getDeptName());
        TestIo.output("deptName", service.getDepartmentName("dept-1"));
        assertEquals(Optional.of("心内科"), service.getDepartmentName("dept-1"));
    }

}
