package com.drizzlepal.domains.tool.infrastructure.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;

@Configuration
@MapperScan("com.drizzlepal.domains.tool.infrastructure.persistence.mapper")
public class ToolMybatisPlusConfig extends AbstractInfrastructureConfig {

}
