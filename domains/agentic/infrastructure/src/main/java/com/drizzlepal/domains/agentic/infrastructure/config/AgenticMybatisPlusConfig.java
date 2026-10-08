package com.drizzlepal.domains.agentic.infrastructure.config;

import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 配置：声明本域 Mapper 扫描包。共享的分页拦截器由通用基础设施模块
 * {@code CommonInfrastructureAutoConfiguration} 自动装配（PostgreSQL 方言）。
 */
@Configuration
@MapperScan("com.drizzlepal.domains.agentic.infrastructure.persistence.mapper")
public class AgenticMybatisPlusConfig extends AbstractInfrastructureConfig {

}
