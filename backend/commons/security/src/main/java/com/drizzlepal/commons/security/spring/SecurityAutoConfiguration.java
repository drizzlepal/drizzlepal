package com.drizzlepal.commons.security.spring;

import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import com.drizzlepal.commons.security.AuthorizationHeaderProvider;
import com.drizzlepal.commons.security.CurrentAccessTokenProvider;
import com.drizzlepal.commons.security.JwtTokenCodec;
import com.drizzlepal.commons.security.PermissionAuditLogger;
import com.drizzlepal.commons.security.PermissionChecker;
import com.drizzlepal.commons.security.TokenCodec;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.security.aspect.PermissionAspect;
import com.drizzlepal.commons.security.crypto.HybridCryptoService;
import com.drizzlepal.commons.security.crypto.HybridCryptoServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;

@AutoConfiguration
@EnableConfigurationProperties(TokenProperties.class)
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class SecurityAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(CurrentAccessTokenProvider.class)
    public CurrentAccessTokenProvider currentAccessTokenProvider(
            java.util.List<AuthorizationHeaderProvider> providers) {
        return () -> {
            for (AuthorizationHeaderProvider provider : providers) {
                String header = provider.getAuthorizationHeader();
                if (header != null && !header.isBlank()) {
                    return header;
                }
            }
            return null;
        };
    }

    @Bean
    @ConditionalOnMissingBean(TokenCodec.class)
    public TokenCodec tokenCodec(ObjectMapper objectMapper, TokenProperties tokenProperties) {
        return new JwtTokenCodec(objectMapper, tokenProperties.getTokenSecret());
    }

    @Bean
    public TokenContextProvider tokenContextProvider(CurrentAccessTokenProvider currentAccessTokenProvider,
            TokenCodec tokenCodec) {
        return new TokenContextProvider(currentAccessTokenProvider, tokenCodec);
    }

    /**
     * 应用层混合加密服务（RSA-OAEP + AES-GCM）：登录等敏感字段传输加密。
     *
     * <p>
     * 通过自动配置装配，保证 WebMvc 切片测试与完整上下文都能拿到同一类型 Bean。
     *
     * @return 混合加密服务
     */
    @Bean
    @ConditionalOnMissingBean(HybridCryptoService.class)
    public HybridCryptoService hybridCryptoService() {
        return new HybridCryptoServiceImpl();
    }

    /**
     * 注解式权限校验切面：拦截 {@code @RequirePermission} 标注的方法。
     *
     * <p>
     * 仅在容器中存在 {@link PermissionChecker} 时装配，避免未接入权限能力的服务启动失败； 需要权限控制的服务应在自己的
     * infrastructure 层提供检查器实现。
     * </p>
     *
     * @param tokenContextProvider   令牌上下文提供者
     * @param permissionChecker      权限检查器
     * @param permissionAuditLogger  权限审计日志记录器
     * @return 权限校验切面
     */
    @Bean
    @ConditionalOnBean(PermissionChecker.class)
    public PermissionAspect permissionAspect(TokenContextProvider tokenContextProvider,
            PermissionChecker permissionChecker, PermissionAuditLogger permissionAuditLogger) {
        return new PermissionAspect(tokenContextProvider, permissionChecker, permissionAuditLogger);
    }

}
