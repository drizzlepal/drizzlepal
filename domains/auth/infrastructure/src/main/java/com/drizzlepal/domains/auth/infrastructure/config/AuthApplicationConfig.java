package com.drizzlepal.domains.auth.infrastructure.config;

import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.commons.security.TokenCodec;
import com.drizzlepal.domains.auth.application.authorization.AuthorizationService;
import com.drizzlepal.domains.auth.application.authorization.AuthorizationServiceImpl;
import com.drizzlepal.domains.auth.application.model.AuthTokenPolicy;
import com.drizzlepal.domains.auth.application.port.RefreshTokenGenerator;
import com.drizzlepal.domains.auth.application.port.RefreshTokenHasher;
import com.drizzlepal.domains.auth.application.repository.AuthQueryRepository;
import com.drizzlepal.domains.auth.application.repository.RefreshTokenRepository;
import com.drizzlepal.domains.auth.application.repository.SessionRepository;
import com.drizzlepal.domains.auth.application.service.AuthApplicationService;
import com.drizzlepal.domains.auth.application.service.AuthApplicationServiceImpl;
import com.drizzlepal.domains.auth.application.service.SettingValueService;
import com.drizzlepal.domains.auth.application.service.SettingValueServiceImpl;
import com.drizzlepal.domains.auth.domain.port.IdentifierGenerator;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoder;
import com.drizzlepal.domains.auth.domain.repository.DataPermissionPolicyRepository;
import com.drizzlepal.domains.auth.domain.repository.SettingRepository;
import com.drizzlepal.domains.auth.domain.repository.SettingValueRepository;
import com.drizzlepal.domains.auth.domain.repository.UserRepository;
import com.drizzlepal.domains.auth.domain.service.AuthDomainService;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.fasterxml.jackson.databind.ObjectMapper;

@Configuration
public class AuthApplicationConfig extends AbstractInfrastructureConfig {

    @Bean
    public AuthDomainService authDomainService(DomainLogger domainLogger) {
        return new AuthDomainService(domainLogger);
    }

    @Bean
    public AuthTokenPolicy authTokenPolicy(AuthProperties authProperties) {
        return new AuthTokenPolicy(authProperties.getToken().getAccessTokenTtl(),
                authProperties.getToken().getRefreshTokenTtl(), authProperties.getToken().getSessionTtl());
    }

    @Bean
    public AuthApplicationService authApplicationService(UserRepository userRepository,
            SessionRepository sessionRepository, RefreshTokenRepository refreshTokenRepository,
            AuthQueryRepository authQueryRepository, PasswordEncoder passwordEncoder,
            IdentifierGenerator identifierGenerator, RefreshTokenGenerator refreshTokenGenerator,
            RefreshTokenHasher refreshTokenHasher, TokenCodec tokenCodec, AuthTokenPolicy authTokenPolicy,
            AuthDomainService authDomainService, SettingValueService settingValueService, DomainLogger domainLogger) {
        return new AuthApplicationServiceImpl(userRepository, sessionRepository, refreshTokenRepository,
                authQueryRepository, passwordEncoder, identifierGenerator, refreshTokenGenerator, refreshTokenHasher,
                tokenCodec, authTokenPolicy, authDomainService, settingValueService, domainLogger);
    }

    @Bean
    public AuthorizationService authorizationService(AuthQueryRepository authQueryRepository,
            DataPermissionPolicyRepository dataPermissionPolicyRepository) {
        return new AuthorizationServiceImpl(authQueryRepository, dataPermissionPolicyRepository);
    }

    @Bean
    public SettingValueService settingValueService(SettingRepository settingRepository,
            SettingValueRepository settingValueRepository, DomainLogger domainLogger, ObjectMapper objectMapper) {
        return new SettingValueServiceImpl(settingRepository, settingValueRepository, domainLogger, objectMapper);
    }

}
