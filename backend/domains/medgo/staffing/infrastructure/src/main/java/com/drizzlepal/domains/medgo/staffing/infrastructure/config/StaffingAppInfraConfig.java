package com.drizzlepal.domains.medgo.staffing.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;
import com.drizzlepal.domains.medgo.staffing.application.assembler.DepartmentAppAssembler;
import com.drizzlepal.domains.medgo.staffing.application.assembler.DoctorAppAssembler;
import com.drizzlepal.domains.medgo.staffing.application.service.StaffingAdminAppService;
import com.drizzlepal.domains.medgo.staffing.application.service.StaffingAdminAppServiceImpl;
import com.drizzlepal.domains.medgo.staffing.application.service.StaffingQueryAppService;
import com.drizzlepal.domains.medgo.staffing.application.service.StaffingQueryAppServiceImpl;
import com.drizzlepal.domains.medgo.staffing.domain.repository.DepartmentRepositoryDomainRepository;
import com.drizzlepal.domains.medgo.staffing.domain.repository.DoctorRepositoryDomainRepository;
import com.drizzlepal.domains.medgo.staffing.domain.repository.StaffingRepositoryDomainRepository;

/** 科室与医生应用装配配置。 */
@Configuration
public class StaffingAppInfraConfig implements InfrastructureConfig {

    /**
     * 装配科室应用装配器。
     *
     * @return 科室装配器
     */
    @Bean
    public DepartmentAppAssembler departmentAssembler() {
        return new DepartmentAppAssembler();
    }

    /**
     * 装配医生应用装配器。
     *
     * @return 医生装配器
     */
    @Bean
    public DoctorAppAssembler doctorAssembler() {
        return new DoctorAppAssembler();
    }

    @Bean
    public StaffingAdminAppService staffingAdminService(DepartmentRepositoryDomainRepository departmentRepository,
            DoctorRepositoryDomainRepository doctorRepository, StaffingRepositoryDomainRepository staffingQueryService,
            DepartmentAppAssembler departmentAssembler, DoctorAppAssembler doctorAssembler, DomainLogger domainLogger) {
        return new StaffingAdminAppServiceImpl(departmentRepository, doctorRepository, staffingQueryService,
                departmentAssembler, doctorAssembler, domainLogger);
    }

    /**
     * 装配科室与医生查询应用服务（供 Dubbo 门面与 Controller 注入）。
     *
     * @param staffingRepository
     *        医生查询仓储
     * @param departmentAssembler
     *        科室装配器
     * @param doctorAssembler
     *        医生装配器
     * @param departmentRepository
     *        科室仓储
     * @return 科室与医生查询应用服务
     */
    @Bean
    public StaffingQueryAppService staffingQueryService(StaffingRepositoryDomainRepository staffingRepository,
            DepartmentAppAssembler departmentAssembler, DoctorAppAssembler doctorAssembler,
            DepartmentRepositoryDomainRepository departmentRepository) {
        return new StaffingQueryAppServiceImpl(staffingRepository, departmentAssembler, doctorAssembler,
                departmentRepository);
    }

}