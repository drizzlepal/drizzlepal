package com.drizzlepal.domains.risk.infrastructure.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;

/**
 * 风控域 MyBatis-Plus 配置：分页拦截器由 common 自动装配提供，这里只扫描 Mapper。
 */
@Configuration
@MapperScan("com.drizzlepal.domains.risk.infrastructure.persistence.mapper")
public class RiskMybatisPlusConfig extends AbstractInfrastructureConfig {

}
