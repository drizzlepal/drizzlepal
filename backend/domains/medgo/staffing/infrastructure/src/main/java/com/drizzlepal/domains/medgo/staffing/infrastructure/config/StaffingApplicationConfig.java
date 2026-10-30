package com.drizzlepal.domains.medgo.staffing.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;
import com.drizzlepal.domains.medgo.staffing.application.assembler.DepartmentAppAssembler;
import com.drizzlepal.domains.medgo.staffing.application.assembler.DoctorAppAssembler;
import com.drizzlepal.domains.medgo.staffing.application.service.StaffingAdminAppService;
import com.drizzlepal.domains.medgo.staffing.application.service.StaffingAdminAppServiceImpl;
import com.drizzlepal.domains.medgo.staffing.domain.repository.DepartmentRepositoryDomainRepository;
import com.drizzlepal.domains.medgo.staffing.domain.repository.DoctorRepositoryDomainRepository;
import com.drizzlepal.domains.medgo.staffing.domain.repository.StaffingRepositoryDomainRepository;

/** 科室与医生应用装配配置。 */
@Configuration
public class StaffingApplicationConfig implements InfrastructureConfig {

    @Bean
    public StaffingAdminAppService staffingAdminService(DepartmentRepositoryDomainRepository departmentRepository,
            DoctorRepositoryDomainRepository doctorRepository, StaffingRepositoryDomainRepository staffingQueryService,
            DepartmentAppAssembler departmentAssembler, DoctorAppAssembler doctorAssembler, DomainLogger domainLogger) {
        return new StaffingAdminAppServiceImpl(departmentRepository, doctorRepository, staffingQueryService,
                departmentAssembler, doctorAssembler, domainLogger);
    }

}