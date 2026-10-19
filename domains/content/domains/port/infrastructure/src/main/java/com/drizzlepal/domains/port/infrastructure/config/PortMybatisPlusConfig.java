package com.drizzlepal.domains.port.infrastructure.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;

@Configuration
@MapperScan("com.drizzlepal.domains.port.infrastructure.persistence.mapper")
public class PortMybatisPlusConfig extends AbstractInfrastructureConfig {

}
