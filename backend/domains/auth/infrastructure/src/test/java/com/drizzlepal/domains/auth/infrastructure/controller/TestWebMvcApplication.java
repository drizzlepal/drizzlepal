package com.drizzlepal.domains.auth.infrastructure.controller;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.ComponentScan.Filter;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;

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
import com.drizzlepal.domains.auth.domain.repository.AuthQueryRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.DataPermissionPolicyRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.RefreshTokenRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.SessionRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.SettingRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.SettingValueRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.UserRepositoryDomainRepository;
import com.drizzlepal.domains.auth.infrastructure.config.AdminAppInfraConfig;
import com.drizzlepal.domains.common.domain.port.DomainLogger;

/**
 * @WebMvcTest Web 层测试的配置，使用 mock @Bean 替代 AdminService 和 repository 接口。
 */
@SpringBootConfiguration
@Import(com.drizzlepal.commons.security.crypto.HybridCryptoServiceImpl.class)
@ComponentScan(basePackages = { "com.drizzlepal.domains.auth.infrastructure.controller",
        "com.drizzlepal.domains.auth.infrastructure.security", "com.drizzlepal.domains.auth.infrastructure.config" },
        excludeFilters = {
                @Filter(type = FilterType.ASSIGNABLE_TYPE,
                        classes = com.drizzlepal.domains.auth.infrastructure.config.AuthMybatisPlusInfraConfig.class),
                @Filter(type = FilterType.ASSIGNABLE_TYPE,
                        classes = com.drizzlepal.domains.auth.infrastructure.config.AuthAppInfraConfig.class),
                @Filter(type = FilterType.ASSIGNABLE_TYPE, classes = AdminAppInfraConfig.class),
                @Filter(type = FilterType.ASSIGNABLE_TYPE,
                        classes = com.drizzlepal.domains.auth.infrastructure.controller.ProfileInfraController.class) })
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
    public UserRepositoryDomainRepository userRepository() {
        return org.mockito.Mockito.mock(UserRepositoryDomainRepository.class);
    }

    @Bean
    public SessionRepositoryDomainRepository sessionRepository() {
        return org.mockito.Mockito.mock(SessionRepositoryDomainRepository.class);
    }

    @Bean
    public RefreshTokenRepositoryDomainRepository refreshTokenRepository() {
        return org.mockito.Mockito.mock(RefreshTokenRepositoryDomainRepository.class);
    }

    @Bean
    public AuthQueryRepositoryDomainRepository authQueryRepository() {
        return org.mockito.Mockito.mock(AuthQueryRepositoryDomainRepository.class);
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
    public DataPermissionPolicyRepositoryDomainRepository dataPermissionPolicyRepository() {
        return org.mockito.Mockito.mock(DataPermissionPolicyRepositoryDomainRepository.class);
    }

    @Bean
    public SettingRepositoryDomainRepository settingRepository() {
        return org.mockito.Mockito.mock(SettingRepositoryDomainRepository.class);
    }

    @Bean
    public SettingValueRepositoryDomainRepository settingValueRepository() {
        return org.mockito.Mockito.mock(SettingValueRepositoryDomainRepository.class);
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
