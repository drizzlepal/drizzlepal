package com.drizzlepal.domains.common.infrastructure.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.application.service.DefaultPermissionAuditLogger;
import com.drizzlepal.commons.security.PermissionAuditLogger;
import com.drizzlepal.commons.security.PermissionChecker;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.security.aspect.PermissionAspect;

/**
 * 通用领域基础设施自动装配： 提供 {@link DomainLogger} 默认适配实现与共享的 MyBatis-Plus
 * 分页拦截器（PostgreSQL）。 各业务域通过本域的 {@code @MapperScan} 与分组配置仅保留自身差异，其余由本装配接管；
 * 若某域已显式提供同名 Bean， 经 {@code @ConditionalOnMissingBean} 自动让位。
 */
@AutoConfiguration
public class CommonInfrastructureAutoConfiguration implements InfrastructureConfig {

    @Bean
    @ConditionalOnMissingBean
    public DomainLogger domainLogger() {
        return new DomainLoggerAdapter();
    }

    /**
     * 权限审计日志记录器：注解式权限校验（{@code @RequirePermission}）的通用实现。
     *
     * <p>
     * 放在通用基础设施装配中，各域（含独立部署的微服务）无需重复实现；若某域需要定制审计字段，
     * 提供自有同类型 Bean 即可覆盖。
     * </p>
     *
     * @param domainLogger 领域日志端口
     * @return 权限审计日志记录器
     */
    @Bean
    @ConditionalOnMissingBean
    public PermissionAuditLogger permissionAuditLogger(DomainLogger domainLogger) {
        return new DefaultPermissionAuditLogger(domainLogger);
    }

    /**
     * 委托式权限检查器：当上下文存在 {@link PermissionChecker.PermissionDelegate} 时自动注册。
     *
     * <p>
     * 各业务域在自己的 *AppInfraConfig 中提供 PermissionDelegate Bean（如委托 AuthRpcApi），
     * 由本自动装配组装为 PermissionChecker 供切面使用。
     * </p>
     *
     * @param delegate 权限判定委托
     * @return 权限检查器
     */
    @Bean
    @ConditionalOnMissingBean(PermissionChecker.class)
    @ConditionalOnBean(PermissionChecker.PermissionDelegate.class)
    public PermissionChecker permissionChecker(PermissionChecker.PermissionDelegate delegate) {
        return new PermissionChecker.DelegatingPermissionChecker(delegate);
    }

    /**
     * 注解式权限校验切面：拦截 {@code @RequirePermission} 标注的方法。
     *
     * <p>
     * 此处在 {@link #permissionChecker} 之后定义，确保 {@link PermissionChecker} Bean 已创建，
     * 避免 {@link SecurityAutoConfiguration} 中的 {@code @ConditionalOnBean(PermissionChecker.class)}
     * 因自动配置类加载顺序问题而未能生效。
     * </p>
     *
     * @param tokenContextProvider   令牌上下文提供者
     * @param permissionChecker      权限检查器
     * @param permissionAuditLogger  权限审计日志记录器
     * @return 权限校验切面
     */
    @Bean
    @ConditionalOnMissingBean(PermissionAspect.class)
    @ConditionalOnBean(PermissionChecker.class)
    public PermissionAspect permissionAspect(TokenContextProvider tokenContextProvider,
            PermissionChecker permissionChecker, PermissionAuditLogger permissionAuditLogger) {
        return new PermissionAspect(tokenContextProvider, permissionChecker, permissionAuditLogger);
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnClass(MybatisPlusInterceptor.class)
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.POSTGRE_SQL));
        return interceptor;
    }

    @Bean
    @ConditionalOnMissingBean
    public DataSourceExceptionTranslator dataSourceExceptionTranslator() {
        return new AbstractDataSourceExceptionTranslator() {
        };
    }

}
