package com.drizzlepal.domains.common.infrastructure.config.spring;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;
import com.drizzlepal.domains.common.infrastructure.config.logging.DomainLoggerAdapter;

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
