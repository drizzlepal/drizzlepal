package com.drizzlepal.domains.medgo.staffing.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;
import com.drizzlepal.domains.medgo.staffing.application.admin.StaffingAdminService;
import com.drizzlepal.domains.medgo.staffing.application.admin.StaffingAdminServiceImpl;
import com.drizzlepal.domains.medgo.staffing.application.StaffingQueryService;
import com.drizzlepal.domains.medgo.staffing.domain.port.StaffingQueryPort;
import com.drizzlepal.domains.medgo.staffing.domain.repository.DepartmentRepository;
import com.drizzlepal.domains.medgo.staffing.domain.repository.DoctorRepository;

/** 科室与医生应用装配配置。 */
@Configuration
public class StaffingApplicationConfig extends AbstractInfrastructureConfig {

    @Bean
    public StaffingAdminService staffingAdminService(DepartmentRepository departmentRepository,
            DoctorRepository doctorRepository, StaffingQueryService staffingQueryService,
            StaffingQueryPort staffingQueryPort, DomainLogger domainLogger) {
        return new StaffingAdminServiceImpl(departmentRepository, doctorRepository, staffingQueryService,
                staffingQueryPort, domainLogger);
    }

}