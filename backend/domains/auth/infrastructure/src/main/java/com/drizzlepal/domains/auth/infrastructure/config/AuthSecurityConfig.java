package com.drizzlepal.domains.auth.infrastructure.config;

import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.drizzlepal.domains.auth.domain.port.PasswordEncoderDomainPort;
import com.drizzlepal.domains.auth.infrastructure.port.BcryptPasswordEncoderAdapter;

@Configuration
public class AuthSecurityConfig implements InfrastructureConfig {

    @Bean
    public PasswordEncoderDomainPort passwordEncoder() {
        return new BcryptPasswordEncoderAdapter(new BCryptPasswordEncoder());
    }

}
