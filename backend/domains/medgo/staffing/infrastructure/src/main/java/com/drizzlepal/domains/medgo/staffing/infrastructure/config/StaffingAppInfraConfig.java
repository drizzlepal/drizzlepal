package com.drizzlepal.domains.medgo.staffing.infrastructure.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.commons.security.PermissionChecker;
import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.auth.api.command.ResolveResourceAccessRpcApiCommand;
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

    /**
     * 权限判定委托：委托 auth 域 RPC 门面判断用户是否拥有指定资源权限。
     *
     * <p>
     * 由 common 自动装配组装为 {@link PermissionChecker} 供切面使用。
     * 单体部署时 {@link AuthRpcApi} 解析为本地实现，微服务部署时需在 Dubbo 配置中注册 AuthRpcApi 引用。
     * </p>
     *
     * @param authRpcApi auth 域 RPC 门面
     * @return 权限判定委托
     */
    @Bean
    @ConditionalOnMissingBean(PermissionChecker.PermissionDelegate.class)
    @ConditionalOnBean(AuthRpcApi.class)
    public PermissionChecker.PermissionDelegate permissionDelegate(AuthRpcApi authRpcApi) {
        return (userId, resourceId) -> authRpcApi
                .resolveResourceAccess(new ResolveResourceAccessRpcApiCommand(userId, resourceId)).isGranted();
    }

}