package com.drizzlepal.domains.auth.infrastructure.controller;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.ComponentScan.Filter;
import org.springframework.context.annotation.FilterType;

import com.baomidou.mybatisplus.autoconfigure.MybatisPlusAutoConfiguration;
import com.drizzlepal.commons.security.CurrentAccessTokenProvider;
import com.drizzlepal.commons.security.JwtTokenCodec;
import com.drizzlepal.commons.security.TokenCodec;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.auth.application.admin.DataPermissionPolicyAdminService;
import com.drizzlepal.domains.auth.application.admin.OrganizationAdminService;
import com.drizzlepal.domains.auth.application.admin.PermissionAdminService;
import com.drizzlepal.domains.auth.application.admin.ResourceAdminService;
import com.drizzlepal.domains.auth.application.admin.RoleAdminService;
import com.drizzlepal.domains.auth.application.admin.SettingAdminService;
import com.drizzlepal.domains.auth.application.admin.UserAdminService;
import com.drizzlepal.domains.auth.application.repository.AuthQueryRepository;
import com.drizzlepal.domains.auth.application.repository.RefreshTokenRepository;
import com.drizzlepal.domains.auth.application.repository.SessionRepository;
import com.drizzlepal.domains.auth.application.service.AuthApplicationService;
import com.drizzlepal.domains.auth.application.service.SettingValueService;
import com.drizzlepal.domains.auth.application.service.SystemBackupService;
import com.drizzlepal.domains.auth.domain.repository.DataPermissionPolicyRepository;
import com.drizzlepal.domains.auth.domain.repository.SettingRepository;
import com.drizzlepal.domains.auth.domain.repository.SettingValueRepository;
import com.drizzlepal.domains.auth.domain.repository.UserRepository;
import com.drizzlepal.domains.auth.infrastructure.config.AdminApplicationConfig;
import com.drizzlepal.domains.common.domain.port.DomainLogger;

/**
 * @WebMvcTest Web 层测试的配置，使用 mock @Bean 替代 AdminService 和 repository 接口。
 */
@SpringBootConfiguration
@ComponentScan(basePackages = { "com.drizzlepal.domains.auth.infrastructure.controller",
        "com.drizzlepal.domains.auth.infrastructure.security", "com.drizzlepal.domains.auth.infrastructure.config" },
        excludeFilters = {
                @Filter(type = FilterType.ASSIGNABLE_TYPE,
                        classes = com.drizzlepal.domains.auth.infrastructure.config.AuthMybatisPlusConfig.class),
                @Filter(type = FilterType.ASSIGNABLE_TYPE,
                        classes = com.drizzlepal.domains.auth.infrastructure.config.AuthApplicationConfig.class),
                @Filter(type = FilterType.ASSIGNABLE_TYPE, classes = AdminApplicationConfig.class) })
@EnableAutoConfiguration(exclude = { org.apache.dubbo.spring.boot.autoconfigure.DubboAutoConfiguration.class,
        org.apache.dubbo.spring.boot.autoconfigure.DubboListenerAutoConfiguration.class,
        org.apache.dubbo.spring.boot.autoconfigure.DubboRelaxedBinding2AutoConfiguration.class,
        org.apache.dubbo.spring.boot.autoconfigure.DubboTripleAutoConfiguration.class,
        MybatisPlusAutoConfiguration.class, DataSourceAutoConfiguration.class,
        DataSourceTransactionManagerAutoConfiguration.class })
public class TestWebMvcApplication {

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

    @Bean
    public DataPermissionPolicyAdminService dataPermissionPolicyAdminService() {
        return org.mockito.Mockito.mock(DataPermissionPolicyAdminService.class);
    }

    @Bean
    public SettingAdminService settingAdminService() {
        return org.mockito.Mockito.mock(SettingAdminService.class);
    }

    @Bean
    public SettingValueService settingValueService() {
        return org.mockito.Mockito.mock(SettingValueService.class);
    }

    @Bean
    public SystemBackupService systemBackupService() {
        return org.mockito.Mockito.mock(SystemBackupService.class);
    }

    @Bean
    public AuthApplicationService authApplicationService() {
        return org.mockito.Mockito.mock(AuthApplicationService.class);
    }

    @Bean
    public com.drizzlepal.domains.auth.application.authorization.AuthorizationService authorizationService() {
        return org.mockito.Mockito
                .mock(com.drizzlepal.domains.auth.application.authorization.AuthorizationService.class);
    }

    @Bean
    public UserRepository userRepository() {
        return org.mockito.Mockito.mock(UserRepository.class);
    }

    @Bean
    public SessionRepository sessionRepository() {
        return org.mockito.Mockito.mock(SessionRepository.class);
    }

    @Bean
    public RefreshTokenRepository refreshTokenRepository() {
        return org.mockito.Mockito.mock(RefreshTokenRepository.class);
    }

    @Bean
    public AuthQueryRepository authQueryRepository() {
        return org.mockito.Mockito.mock(AuthQueryRepository.class);
    }

    @Bean
    public CurrentAccessTokenProvider currentAccessTokenProvider() {
        return org.mockito.Mockito.mock(CurrentAccessTokenProvider.class);
    }

    @Bean
    public DomainLogger domainLogger() {
        return org.mockito.Mockito.mock(DomainLogger.class);
    }

    @Bean
    public DataPermissionPolicyRepository dataPermissionPolicyRepository() {
        return org.mockito.Mockito.mock(DataPermissionPolicyRepository.class);
    }

    @Bean
    public SettingRepository settingRepository() {
        return org.mockito.Mockito.mock(SettingRepository.class);
    }

    @Bean
    public SettingValueRepository settingValueRepository() {
        return org.mockito.Mockito.mock(SettingValueRepository.class);
    }

    @Bean
    public TokenCodec tokenCodec() {
        return new JwtTokenCodec(new com.fasterxml.jackson.databind.ObjectMapper(), "test-secret");
    }

    @Bean
    public TokenContextProvider tokenContextProvider() {
        return org.mockito.Mockito.mock(TokenContextProvider.class);
    }

}
