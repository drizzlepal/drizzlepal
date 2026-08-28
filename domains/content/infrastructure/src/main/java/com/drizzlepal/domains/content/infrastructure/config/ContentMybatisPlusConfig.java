package com.drizzlepal.domains.content.infrastructure.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;
import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;

@Configuration
@MapperScan("com.drizzlepal.domains.content.infrastructure.persistence.mapper")
public class ContentMybatisPlusConfig extends AbstractInfrastructureConfig {

}
