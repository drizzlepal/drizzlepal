package com.drizzlepal.domains.medgo.staffing.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;
import com.drizzlepal.domains.medgo.staffing.application.admin.StaffingAdminService;
import com.drizzlepal.domains.medgo.staffing.application.admin.StaffingAdminServiceImpl;
import com.drizzlepal.domains.medgo.staffing.application.StaffingQueryService;
import com.drizzlepal.domains.medgo.staffing.domain.repository.DepartmentRepository;
import com.drizzlepal.domains.medgo.staffing.domain.repository.DoctorRepository;

/** 科室与医生应用装配配置。 */
@Configuration
public class StaffingApplicationConfig extends AbstractInfrastructureConfig {

    /**
     * 装配科室与医生管理服务。
     *
     * @param departmentRepository
     *        科室仓储
     * @param doctorRepository
     *        医生仓储
     * @param staffingQueryService
     *        科室与医生查询服务
     * @param domainLogger
     *        领域日志
     * @return 科室与医生管理服务
     */
    @Bean
    public StaffingAdminService staffingAdminService(DepartmentRepository departmentRepository,
            DoctorRepository doctorRepository, StaffingQueryService staffingQueryService, DomainLogger domainLogger) {
        return new StaffingAdminServiceImpl(departmentRepository, doctorRepository, staffingQueryService,
                domainLogger);
    }

}