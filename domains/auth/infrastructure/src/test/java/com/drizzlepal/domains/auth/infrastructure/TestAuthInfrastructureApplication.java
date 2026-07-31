package com.drizzlepal.domains.auth.infrastructure;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.ComponentScan.Filter;
import org.springframework.context.annotation.FilterType;

import com.drizzlepal.domains.auth.application.admin.OrganizationAdminService;
import com.drizzlepal.domains.auth.application.admin.PermissionAdminService;
import com.drizzlepal.domains.auth.application.admin.ResourceAdminService;
import com.drizzlepal.domains.auth.application.admin.RoleAdminService;
import com.drizzlepal.domains.auth.application.admin.UserAdminService;

/**
 * @SpringBootTest 集成测试的配置，启用全部自动配置（排除 Dubbo）， 通过 @ComponentScan 发现
 *                 infrastructure 下所有 bean（controller、persistence 等）。
 */
@SpringBootConfiguration
@ComponentScan(basePackages = "com.drizzlepal.domains.auth.infrastructure",
        excludeFilters = { @Filter(type = FilterType.ASSIGNABLE_TYPE,
                classes = com.drizzlepal.domains.auth.infrastructure.controller.TestWebMvcApplication.class) })
@EnableAutoConfiguration(exclude = { org.apache.dubbo.spring.boot.autoconfigure.DubboAutoConfiguration.class,
        org.apache.dubbo.spring.boot.autoconfigure.DubboListenerAutoConfiguration.class,
        org.apache.dubbo.spring.boot.autoconfigure.DubboRelaxedBinding2AutoConfiguration.class,
        org.apache.dubbo.spring.boot.autoconfigure.DubboTripleAutoConfiguration.class, })
public class TestAuthInfrastructureApplication {

    @Bean
    public OrganizationAdminService organizationAdminService() {
        return org.mockito.Mockito.mock(OrganizationAdminService.class);
    }

    @Bean
    public UserAdminService userAdminService() {
        return org.mockito.Mockito.mock(UserAdminService.class);
    }

    @Bean
    public RoleAdminService roleAdminService() {
        return org.mockito.Mockito.mock(RoleAdminService.class);
    }

    @Bean
    public PermissionAdminService permissionAdminService() {
        return org.mockito.Mockito.mock(PermissionAdminService.class);
    }

    @Bean
    public ResourceAdminService resourceAdminService() {
        return org.mockito.Mockito.mock(ResourceAdminService.class);
    }

}
