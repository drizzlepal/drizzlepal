package com.drizzlepal.domains.auth.infrastructure.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@MapperScan("com.drizzlepal.domains.auth.infrastructure.persistence.mapper")
public class AuthMybatisPlusConfig { }
