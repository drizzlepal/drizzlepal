package com.drizzlepal.domains.resume.infrastructure.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

/** 简历 MyBatis-Plus Mapper 扫描配置。 */
@Configuration
@MapperScan("com.drizzlepal.domains.resume.infrastructure.persistence.mapper")
public  class ResumeMybatisPlusInfraConfig implements InfrastructureConfig {

}
