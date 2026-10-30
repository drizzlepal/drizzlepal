package com.drizzlepal.domains.auth.infrastructure.config;

import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.drizzlepal.domains.auth.domain.port.PasswordEncoderDomainPort;
import com.drizzlepal.domains.auth.infrastructure.port.BcryptPasswordEncoderInfraPort;

@Configuration
public  class AuthSecurityInfraConfig implements InfrastructureConfig {

    @Bean
    public PasswordEncoderDomainPort passwordEncoder() {
        return new BcryptPasswordEncoderInfraPort(new BCryptPasswordEncoder());
    }

}
