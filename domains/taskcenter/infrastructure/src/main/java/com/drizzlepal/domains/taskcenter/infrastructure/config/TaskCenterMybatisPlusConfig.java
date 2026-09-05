package com.drizzlepal.domains.taskcenter.infrastructure.config;

import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

/** MyBatis-Plus 配置。 */
@Configuration
@MapperScan("com.drizzlepal.domains.taskcenter.infrastructure.persistence.mapper")
public class TaskCenterMybatisPlusConfig extends AbstractInfrastructureConfig { }
