package com.drizzlepal.domains.workflow.infrastructure.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

/** MyBatis-Plus 配置。 */
@Configuration
@MapperScan("com.drizzlepal.domains.workflow.infrastructure.persistence.mapper")
public class WorkflowMybatisPlusConfig implements InfrastructureConfig {}