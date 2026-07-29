package com.drizzlepal.domains.auth.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.auth.domain.application.model.AuthTokenPolicy;
import com.drizzlepal.domains.auth.domain.application.service.AuthApplicationService;
import com.drizzlepal.domains.auth.domain.application.service.AuthApplicationServiceImpl;
import com.drizzlepal.domains.auth.domain.port.AccessTokenCodec;
import com.drizzlepal.domains.auth.domain.port.IdentifierGenerator;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoder;
import com.drizzlepal.domains.auth.domain.port.RefreshTokenGenerator;
import com.drizzlepal.domains.auth.domain.port.RefreshTokenHasher;
import com.drizzlepal.domains.auth.domain.repository.AuthQueryRepository;
import com.drizzlepal.domains.auth.domain.repository.RefreshTokenRepository;
import com.drizzlepal.domains.auth.domain.repository.SessionRepository;
import com.drizzlepal.domains.auth.domain.repository.UserRepository;
import com.drizzlepal.domains.auth.domain.service.AuthDomainService;
import com.drizzlepal.domains.auth.infrastructure.security.AuthTokenProperties;

@Configuration
public class AuthApplicationConfig {

    @Bean
    public AuthDomainService authDomainService() {
        return new AuthDomainService();
    }

    @Bean
    public AuthTokenPolicy authTokenPolicy(AuthTokenProperties authTokenProperties) {
        return new AuthTokenPolicy(authTokenProperties.getAccessTokenTtl(), authTokenProperties.getRefreshTokenTtl(),
                authTokenProperties.getSessionTtl());
    }

    @Bean
    public AuthApplicationService authApplicationService(UserRepository userRepository,
            SessionRepository sessionRepository, RefreshTokenRepository refreshTokenRepository,
            AuthQueryRepository authQueryRepository, PasswordEncoder passwordEncoder,
            IdentifierGenerator identifierGenerator, RefreshTokenGenerator refreshTokenGenerator,
            RefreshTokenHasher refreshTokenHasher, AccessTokenCodec accessTokenCodec,
            AuthTokenPolicy authTokenPolicy,
            AuthDomainService authDomainService) {
        return new AuthApplicationServiceImpl(userRepository, sessionRepository, refreshTokenRepository,
                authQueryRepository, passwordEncoder, identifierGenerator, refreshTokenGenerator,
                refreshTokenHasher, accessTokenCodec, authTokenPolicy, authDomainService);
    }

}
