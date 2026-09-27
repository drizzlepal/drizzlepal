package com.drizzlepal.domains.medgo.shift.infrastructure.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;

/** 号源排班 MyBatis-Plus 配置。 */
@Configuration
@MapperScan("com.drizzlepal.domains.medgo.shift.infrastructure.persistence.mapper")
public class ShiftMybatisPlusConfig extends AbstractInfrastructureConfig {

}