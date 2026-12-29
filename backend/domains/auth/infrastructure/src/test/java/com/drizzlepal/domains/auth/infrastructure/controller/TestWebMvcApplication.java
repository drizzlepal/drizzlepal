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
import com.drizzlepal.commons.security.crypto.HybridCryptoService;
import com.drizzlepal.domains.auth.application.service.AuthAppService;
import com.drizzlepal.domains.auth.application.service.OrganizationAppService;
import com.drizzlepal.domains.auth.application.service.PermissionAppService;
import com.drizzlepal.domains.auth.application.service.ProfileAppService;
import com.drizzlepal.domains.auth.application.service.ResourceAppService;
import com.drizzlepal.domains.auth.application.service.RoleAppService;
import com.drizzlepal.domains.auth.application.service.SettingAppService;
import com.drizzlepal.domains.auth.application.service.SettingValueAppService;
import com.drizzlepal.domains.auth.application.service.SystemBackupAppService;
import com.drizzlepal.domains.auth.application.service.UserAppService;
import com.drizzlepal.domains.auth.infrastructure.config.AuthAppInfraConfig;
import com.drizzlepal.domains.auth.infrastructure.config.AuthMybatisPlusInfraConfig;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * {@code @WebMvcTest} Web 层测试的配置，仅扫描 controller 包，通过 mock @Bean 替代
 * application 服务与令牌编解码器，避免加载 MyBatis Mapper 与数据源。
 */
@SpringBootConfiguration
@ComponentScan(basePackages = { "com.drizzlepal.domains.auth.infrastructure.controller" },
        excludeFilters = {
                @Filter(type = FilterType.ASSIGNABLE_TYPE, classes = AuthMybatisPlusInfraConfig.class),
                @Filter(type = FilterType.ASSIGNABLE_TYPE, classes = AuthAppInfraConfig.class) })
@EnableAutoConfiguration(exclude = { org.apache.dubbo.spring.boot.autoconfigure.DubboAutoConfiguration.class,
        org.apache.dubbo.spring.boot.autoconfigure.DubboListenerAutoConfiguration.class,
        org.apache.dubbo.spring.boot.autoconfigure.DubboRelaxedBinding2AutoConfiguration.class,
        org.apache.dubbo.spring.boot.autoconfigure.DubboTripleAutoConfiguration.class,
        MybatisPlusAutoConfiguration.class, DataSourceAutoConfiguration.class,
        DataSourceTransactionManagerAutoConfiguration.class })
public class TestWebMvcApplication {

    @Bean
    public AuthAppService authApplicationService() {
        return org.mockito.Mockito.mock(AuthAppService.class);
    }

    @Bean
    public UserAppService userAdminService() {
        return org.mockito.Mockito.mock(UserAppService.class);
    }

    @Bean
    public OrganizationAppService organizationAdminService() {
        return org.mockito.Mockito.mock(OrganizationAppService.class);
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
    public ProfileAppService profileAppService() {
        return org.mockito.Mockito.mock(ProfileAppService.class);
    }

    @Bean
    public TokenContextProvider tokenContextProvider() {
        return org.mockito.Mockito.mock(TokenContextProvider.class);
    }

    @Bean
    public CurrentAccessTokenProvider currentAccessTokenProvider() {
        return org.mockito.Mockito.mock(CurrentAccessTokenProvider.class);
    }

    @Bean
    public TokenCodec tokenCodec() {
        return new JwtTokenCodec(new ObjectMapper(), "test-secret");
    }

    @Bean
    public HybridCryptoService hybridCryptoService() {
        return org.mockito.Mockito.mock(HybridCryptoService.class);
    }

}
