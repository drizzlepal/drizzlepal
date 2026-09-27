package com.drizzlepal.domains.medgo.staffing.infrastructure.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;

/** 科室与医生 MyBatis-Plus 配置。 */
@Configuration
@MapperScan("com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.mapper")
public class StaffingMybatisPlusConfig extends AbstractInfrastructureConfig {

}