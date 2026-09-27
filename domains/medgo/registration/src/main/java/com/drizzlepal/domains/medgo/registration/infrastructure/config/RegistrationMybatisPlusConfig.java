package com.drizzlepal.domains.medgo.registration.infrastructure.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;

/** 挂号 MyBatis-Plus 配置。 */
@Configuration
@MapperScan("com.drizzlepal.domains.medgo.registration.infrastructure.persistence.mapper")
public class RegistrationMybatisPlusConfig extends AbstractInfrastructureConfig {

}