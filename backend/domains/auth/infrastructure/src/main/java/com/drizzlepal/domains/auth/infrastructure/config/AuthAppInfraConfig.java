package com.drizzlepal.domains.auth.infrastructure.config;

import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import com.drizzlepal.commons.cache.api.CacheManager;
import com.drizzlepal.commons.security.TokenCodec;
import com.drizzlepal.domains.auth.application.model.AuthTokenPolicyAppModel;
import com.drizzlepal.domains.auth.application.port.RefreshTokenGeneratorAppPort;
import com.drizzlepal.domains.auth.application.port.RefreshTokenHasherAppPort;
import com.drizzlepal.domains.auth.application.service.AuthAppService;
import com.drizzlepal.domains.auth.application.service.AuthAppServiceImpl;
import com.drizzlepal.domains.auth.application.service.AuthDomainAppService;
import com.drizzlepal.domains.auth.application.service.AuthorizationAppService;
import com.drizzlepal.domains.auth.application.service.AuthorizationAppServiceImpl;
import com.drizzlepal.domains.auth.application.service.CachingAuthorizationAppService;
import com.drizzlepal.domains.auth.application.service.SettingValueAppService;
import com.drizzlepal.domains.auth.application.service.SettingValueAppServiceImpl;
import com.drizzlepal.domains.auth.application.port.CacheableAppPort;
import com.drizzlepal.domains.auth.application.port.LoginAuditRecorderAppPort;
import com.drizzlepal.domains.auth.domain.port.IdentifierGeneratorDomainPort;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoderDomainPort;
import com.drizzlepal.domains.auth.domain.repository.AuthQueryRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.DataPermissionPolicyRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.RefreshTokenRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.SessionRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.SettingRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.SettingValueRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.UserRepositoryDomainRepository;
import com.drizzlepal.domains.auth.infrastructure.persistence.repository.AuthQueryInfraRepository;
import com.drizzlepal.domains.auth.infrastructure.persistence.repository.CachingAuthQueryRepositoryInfraRepository;
import com.drizzlepal.domains.auth.infrastructure.port.PermissionCacheInfraPort;
import com.drizzlepal.domains.auth.domain.port.PermissionCachePortDomainPort;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.fasterxml.jackson.databind.ObjectMapper;

@Configuration
public class AuthAppInfraConfig implements InfrastructureConfig {

    @Bean
    public AuthDomainAppService authDomainService(DomainLogger domainLogger) {
        return new AuthDomainAppService(domainLogger);
    }

    @Bean
    public AuthTokenPolicyAppModel authTokenPolicy(AuthPropertiesInfraConfig authProperties) {
        return new AuthTokenPolicyAppModel(authProperties.getToken().getAccessTokenTtl(),
                authProperties.getToken().getRefreshTokenTtl(), authProperties.getToken().getSessionTtl());
    }

    /**
     * 权限查询缓存装饰器（Primary）：替换真实仓储注入点，读路径走缓存。
     *
     * @param authQueryRepositoryImpl
     *        真实权限查询仓储实现
     * @param cacheManager
     *        缓存管理器
     * @return 缓存装饰器
     */
    @Bean
    @Primary
    public CachingAuthQueryRepositoryInfraRepository cachingAuthQueryRepository(
            AuthQueryInfraRepository authQueryRepositoryImpl, CacheManager cacheManager) {
        return new CachingAuthQueryRepositoryInfraRepository(authQueryRepositoryImpl, cacheManager);
    }

    @Bean
    public AuthAppService authApplicationService(UserRepositoryDomainRepository userRepository,
            SessionRepositoryDomainRepository sessionRepository,
            RefreshTokenRepositoryDomainRepository refreshTokenRepository,
            AuthQueryRepositoryDomainRepository authQueryRepository, PasswordEncoderDomainPort passwordEncoder,
            IdentifierGeneratorDomainPort identifierGenerator, RefreshTokenGeneratorAppPort refreshTokenGenerator,
            RefreshTokenHasherAppPort refreshTokenHasher, TokenCodec tokenCodec,
            AuthTokenPolicyAppModel authTokenPolicy, AuthDomainAppService authDomainService,
            SettingValueAppService settingValueService, DomainLogger domainLogger,
            LoginAuditRecorderAppPort loginAuditRecorder) {
        return new AuthAppServiceImpl(userRepository, sessionRepository, refreshTokenRepository, authQueryRepository,
                passwordEncoder, identifierGenerator, refreshTokenGenerator, refreshTokenHasher, tokenCodec,
                authTokenPolicy, authDomainService, settingValueService, domainLogger, loginAuditRecorder);
    }

    /**
     * 授权服务（缓存装饰器）：功能权限/数据权限读路径走缓存。
     *
     * @param authQueryRepository
     *        权限查询仓储（缓存装饰器）
     * @param dataPermissionPolicyRepository
     *        数据权限策略仓储
     * @param cacheManager
     *        缓存管理器
     * @return 授权服务
     */
    @Bean
    public AuthorizationAppService authorizationService(AuthQueryRepositoryDomainRepository authQueryRepository,
            DataPermissionPolicyRepositoryDomainRepository dataPermissionPolicyRepository,
            CacheableAppPort cacheablePort) {
        return new CachingAuthorizationAppService(
                new AuthorizationAppServiceImpl(authQueryRepository, dataPermissionPolicyRepository), cacheablePort);
    }

    @Bean
    public PermissionCachePortDomainPort permissionCachePort(
            CachingAuthQueryRepositoryInfraRepository cachingAuthQueryRepository, CacheManager cacheManager) {
        return new PermissionCacheInfraPort(cachingAuthQueryRepository, cacheManager);
    }

    @Bean
    public SettingValueAppService settingValueService(SettingRepositoryDomainRepository settingRepository,
            SettingValueRepositoryDomainRepository settingValueRepository, DomainLogger domainLogger,
            ObjectMapper objectMapper) {
        return new SettingValueAppServiceImpl(settingRepository, settingValueRepository, domainLogger, objectMapper);
    }

}
