package com.drizzlepal.domains.medgo.staffing.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;
import com.drizzlepal.domains.medgo.staffing.application.assembler.DepartmentAssember;
import com.drizzlepal.domains.medgo.staffing.application.assembler.DoctorAssember;
import com.drizzlepal.domains.medgo.staffing.application.service.StaffingAdminService;
import com.drizzlepal.domains.medgo.staffing.application.service.StaffingAdminServiceImpl;
import com.drizzlepal.domains.medgo.staffing.domain.repository.DepartmentRepository;
import com.drizzlepal.domains.medgo.staffing.domain.repository.DoctorRepository;
import com.drizzlepal.domains.medgo.staffing.domain.repository.StaffingRepository;

/** 科室与医生应用装配配置。 */
@Configuration
public class StaffingApplicationConfig implements InfrastructureConfig {

    @Bean
    public StaffingAdminService staffingAdminService(DepartmentRepository departmentRepository,
            DoctorRepository doctorRepository, StaffingRepository staffingQueryService,
            DepartmentAssember departmentAssembler, DoctorAssember doctorAssembler, DomainLogger domainLogger) {
        return new StaffingAdminServiceImpl(departmentRepository, doctorRepository, staffingQueryService,
                departmentAssembler, doctorAssembler, domainLogger);
    }

}