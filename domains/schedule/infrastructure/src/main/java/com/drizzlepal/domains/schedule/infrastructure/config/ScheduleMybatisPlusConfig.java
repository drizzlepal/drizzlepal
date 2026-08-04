package com.drizzlepal.domains.schedule.infrastructure.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@MapperScan("com.drizzlepal.domains.schedule.infrastructure.persistence.mapper")
public class ScheduleMybatisPlusConfig {

}
