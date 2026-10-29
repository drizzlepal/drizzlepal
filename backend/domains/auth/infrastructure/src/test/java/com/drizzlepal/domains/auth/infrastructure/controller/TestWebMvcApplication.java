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
import com.drizzlepal.domains.auth.application.service.AuthAppService;
import com.drizzlepal.domains.auth.application.service.DataPermissionPolicyAppService;
import com.drizzlepal.domains.auth.application.service.OrganizationAppService;
import com.drizzlepal.domains.auth.application.service.PermissionAppService;
import com.drizzlepal.domains.auth.application.service.ResourceAppService;
import com.drizzlepal.domains.auth.application.service.RoleAppService;
import com.drizzlepal.domains.auth.application.service.SettingAppService;
import com.drizzlepal.domains.auth.application.service.SettingValueAppService;
import com.drizzlepal.domains.auth.application.service.SystemBackupAppService;
import com.drizzlepal.domains.auth.application.service.UserAppService;
import com.drizzlepal.domains.auth.domain.repository.AuthQueryRepository;
import com.drizzlepal.domains.auth.domain.repository.DataPermissionPolicyRepository;
import com.drizzlepal.domains.auth.domain.repository.RefreshTokenRepository;
import com.drizzlepal.domains.auth.domain.repository.SessionRepository;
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
    public OrganizationAppService organizationAdminService() {
        return org.mockito.Mockito.mock(OrganizationAppService.class);
    }

    @Bean
    public UserAppService userAdminService() {
        return org.mockito.Mockito.mock(UserAppService.class);
    }

    @Bean
    public RoleAppService roleAdminService() {
        return org.mockito.Mockito.mock(RoleAppService.class);
    }

    @Bean
    public PermissionAppService permissionAdminService() {
        return org.mockito.Mockito.mock(PermissionAppService.class);
    }

    @Bean
    public ResourceAppService resourceAdminService() {
        return org.mockito.Mockito.mock(ResourceAppService.class);
    }

    @Bean
    public DataPermissionPolicyAppService dataPermissionPolicyAdminService() {
        return org.mockito.Mockito.mock(DataPermissionPolicyAppService.class);
    }

    @Bean
    public SettingAppService settingAdminService() {
        return org.mockito.Mockito.mock(SettingAppService.class);
    }

    @Bean
    public SettingValueAppService settingValueService() {
        return org.mockito.Mockito.mock(SettingValueAppService.class);
    }

    @Bean
    public SystemBackupAppService systemBackupService() {
        return org.mockito.Mockito.mock(SystemBackupAppService.class);
    }

    @Bean
    public AuthAppService authApplicationService() {
        return org.mockito.Mockito.mock(AuthAppService.class);
    }

    @Bean
    public com.drizzlepal.domains.auth.application.service.AuthorizationAppService authorizationService() {
        return org.mockito.Mockito.mock(com.drizzlepal.domains.auth.application.service.AuthorizationAppService.class);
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
