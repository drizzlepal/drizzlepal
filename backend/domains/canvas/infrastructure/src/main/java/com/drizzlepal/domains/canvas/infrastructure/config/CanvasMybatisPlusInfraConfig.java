package com.drizzlepal.domains.canvas.infrastructure.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

/** 画布 MyBatis-Plus Mapper 扫描配置。 */
@Configuration
@MapperScan("com.drizzlepal.domains.canvas.infrastructure.persistence.mapper")
public class CanvasMybatisPlusInfraConfig implements InfrastructureConfig {

}
