package com.drizzlepal.domains.auth.infrastructure.config;

import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import com.drizzlepal.commons.cache.api.CacheManager;
import com.drizzlepal.commons.security.TokenCodec;
import com.drizzlepal.domains.auth.application.model.AuthTokenPolicy;
import com.drizzlepal.domains.auth.application.port.RefreshTokenGenerator;
import com.drizzlepal.domains.auth.application.port.RefreshTokenHasher;
import com.drizzlepal.domains.auth.application.service.AuthApplicationService;
import com.drizzlepal.domains.auth.application.service.AuthApplicationServiceImpl;
import com.drizzlepal.domains.auth.application.service.AuthDomainService;
import com.drizzlepal.domains.auth.application.service.AuthorizationService;
import com.drizzlepal.domains.auth.application.service.AuthorizationServiceImpl;
import com.drizzlepal.domains.auth.application.service.CachingAuthorizationService;
import com.drizzlepal.domains.auth.application.service.SettingValueService;
import com.drizzlepal.domains.auth.application.service.SettingValueServiceImpl;
import com.drizzlepal.domains.auth.application.port.CacheablePort;
import com.drizzlepal.domains.auth.application.port.LoginAuditRecorder;
import com.drizzlepal.domains.auth.domain.port.IdentifierGenerator;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoder;
import com.drizzlepal.domains.auth.domain.repository.AuthQueryRepository;
import com.drizzlepal.domains.auth.domain.repository.DataPermissionPolicyRepository;
import com.drizzlepal.domains.auth.domain.repository.RefreshTokenRepository;
import com.drizzlepal.domains.auth.domain.repository.SessionRepository;
import com.drizzlepal.domains.auth.domain.repository.SettingRepository;
import com.drizzlepal.domains.auth.domain.repository.SettingValueRepository;
import com.drizzlepal.domains.auth.domain.repository.UserRepository;
import com.drizzlepal.domains.auth.infrastructure.persistence.repository.AuthQueryRepositoryImpl;
import com.drizzlepal.domains.auth.infrastructure.persistence.repository.CachingAuthQueryRepository;
import com.drizzlepal.domains.auth.infrastructure.port.PermissionCachePortImpl;
import com.drizzlepal.domains.auth.domain.port.PermissionCachePort;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.fasterxml.jackson.databind.ObjectMapper;

@Configuration
public class AuthApplicationConfig implements InfrastructureConfig {

    @Bean
    public AuthDomainService authDomainService(DomainLogger domainLogger) {
        return new AuthDomainService(domainLogger);
    }

    @Bean
    public AuthTokenPolicy authTokenPolicy(AuthProperties authProperties) {
        return new AuthTokenPolicy(authProperties.getToken().getAccessTokenTtl(),
                authProperties.getToken().getRefreshTokenTtl(), authProperties.getToken().getSessionTtl());
    }

    /**
     * 权限查询缓存装饰器（Primary）：替换真实仓储注入点，读路径走缓存。
     *
     * @param authQueryRepositoryImpl 真实权限查询仓储实现
     * @param cacheManager            缓存管理器
     * @return 缓存装饰器
     */
    @Bean
    @Primary
    public CachingAuthQueryRepository cachingAuthQueryRepository(AuthQueryRepositoryImpl authQueryRepositoryImpl,
            CacheManager cacheManager) {
        return new CachingAuthQueryRepository(authQueryRepositoryImpl, cacheManager);
    }

    @Bean
    public AuthApplicationService authApplicationService(UserRepository userRepository,
            SessionRepository sessionRepository, RefreshTokenRepository refreshTokenRepository,
            AuthQueryRepository authQueryRepository, PasswordEncoder passwordEncoder,
            IdentifierGenerator identifierGenerator, RefreshTokenGenerator refreshTokenGenerator,
            RefreshTokenHasher refreshTokenHasher, TokenCodec tokenCodec, AuthTokenPolicy authTokenPolicy,
            AuthDomainService authDomainService, SettingValueService settingValueService, DomainLogger domainLogger,
            LoginAuditRecorder loginAuditRecorder) {
        return new AuthApplicationServiceImpl(userRepository, sessionRepository, refreshTokenRepository,
                authQueryRepository, passwordEncoder, identifierGenerator, refreshTokenGenerator, refreshTokenHasher,
                tokenCodec, authTokenPolicy, authDomainService, settingValueService, domainLogger, loginAuditRecorder);
    }

    /**
     * 授权服务（缓存装饰器）：功能权限/数据权限读路径走缓存。
     *
     * @param authQueryRepository            权限查询仓储（缓存装饰器）
     * @param dataPermissionPolicyRepository 数据权限策略仓储
     * @param cacheManager                   缓存管理器
     * @return 授权服务
     */
    @Bean
    public AuthorizationService authorizationService(AuthQueryRepository authQueryRepository,
            DataPermissionPolicyRepository dataPermissionPolicyRepository, CacheablePort cacheablePort) {
        return new CachingAuthorizationService(
                new AuthorizationServiceImpl(authQueryRepository, dataPermissionPolicyRepository), cacheablePort);
    }

    @Bean
    public PermissionCachePort permissionCachePort(CachingAuthQueryRepository cachingAuthQueryRepository,
            CacheManager cacheManager) {
        return new PermissionCachePortImpl(cachingAuthQueryRepository, cacheManager);
    }

    @Bean
    public SettingValueService settingValueService(SettingRepository settingRepository,
            SettingValueRepository settingValueRepository, DomainLogger domainLogger, ObjectMapper objectMapper) {
        return new SettingValueServiceImpl(settingRepository, settingValueRepository, domainLogger, objectMapper);
    }

}
