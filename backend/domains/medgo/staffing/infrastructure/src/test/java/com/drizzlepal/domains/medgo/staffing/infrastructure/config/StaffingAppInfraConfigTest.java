package com.drizzlepal.domains.medgo.staffing.infrastructure.config;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.medgo.staffing.application.assembler.DepartmentAppAssembler;
import com.drizzlepal.domains.medgo.staffing.application.assembler.DoctorAppAssembler;
import com.drizzlepal.domains.medgo.staffing.application.service.StaffingAdminAppService;
import com.drizzlepal.domains.medgo.staffing.application.service.StaffingQueryAppService;
import com.drizzlepal.domains.medgo.staffing.domain.repository.DepartmentRepositoryDomainRepository;
import com.drizzlepal.domains.medgo.staffing.domain.repository.DoctorRepositoryDomainRepository;
import com.drizzlepal.domains.medgo.staffing.domain.repository.StaffingRepositoryDomainRepository;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StaffingAppInfraConfigTest {

    @Test
    void shouldDepartmentAssembler() {
        StaffingAppInfraConfig config = new StaffingAppInfraConfig();
        TestIo.input("config", config);
        DepartmentAppAssembler assembler = config.departmentAssembler();
        TestIo.output("assembler", assembler);
        assertNotNull(assembler);
    }

    @Test
    void shouldDoctorAssembler() {
        StaffingAppInfraConfig config = new StaffingAppInfraConfig();
        TestIo.input("config", config);
        DoctorAppAssembler assembler = config.doctorAssembler();
        TestIo.output("assembler", assembler);
        assertNotNull(assembler);
    }

    @Test
    void shouldStaffingQueryService() {
        StaffingAppInfraConfig config = new StaffingAppInfraConfig();
        StaffingRepositoryDomainRepository staffingRepository = mock(StaffingRepositoryDomainRepository.class);
        DepartmentAppAssembler departmentAssembler = new DepartmentAppAssembler();
        DoctorAppAssembler doctorAssembler = new DoctorAppAssembler();
        DepartmentRepositoryDomainRepository departmentRepository = mock(DepartmentRepositoryDomainRepository.class);
        TestIo.input("staffingRepository", staffingRepository);
        StaffingQueryAppService service = config.staffingQueryService(staffingRepository, departmentAssembler,
                doctorAssembler, departmentRepository);
        TestIo.output("service", service);
        assertNotNull(service);
    }

    @Test
    void shouldStaffingAdminService() {
        StaffingAppInfraConfig config = new StaffingAppInfraConfig();
        DepartmentRepositoryDomainRepository departmentRepository = mock(DepartmentRepositoryDomainRepository.class);
        DoctorRepositoryDomainRepository doctorRepository = mock(DoctorRepositoryDomainRepository.class);
        StaffingRepositoryDomainRepository staffingQueryService = mock(StaffingRepositoryDomainRepository.class);
        DepartmentAppAssembler departmentAssembler = new DepartmentAppAssembler();
        DoctorAppAssembler doctorAssembler = new DoctorAppAssembler();
        DomainLogger domainLogger = mock(DomainLogger.class);
        TestIo.input("departmentRepository", departmentRepository);
        StaffingAdminAppService service = config.staffingAdminService(departmentRepository, doctorRepository,
                staffingQueryService, departmentAssembler, doctorAssembler, domainLogger);
        TestIo.output("service", service);
        assertNotNull(service);
    }

}
