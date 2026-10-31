package com.drizzlepal.domains.audit.infrastructure.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.audit.application.service.AuditIngestAppService;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

/**
 * 管理端审计拦截器装配：{@code /api/admin/**} 写请求经兜底拦截器采集（日志查询接口排除）。
 */
@Configuration
public class AdminAuditWebMvcInfraConfig implements InfrastructureConfig, WebMvcConfigurer {

    private final AuditIngestAppService ingestService;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造拦截器装配配置。
     *
     * @param ingestService
     *        审计采集应用服务
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public AdminAuditWebMvcInfraConfig(AuditIngestAppService ingestService, TokenContextProvider tokenContextProvider) {
        this.ingestService = ingestService;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new AdminOperationAuditInterceptorInfraConfig(ingestService, tokenContextProvider))
                .addPathPatterns("/api/admin/**").excludePathPatterns("/api/admin/logs/**");
    }
}
