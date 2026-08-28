package com.drizzlepal.domains.auth.infrastructure.config;

import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.drizzlepal.domains.auth.domain.port.PasswordEncoder;
import com.drizzlepal.domains.auth.infrastructure.security.BcryptPasswordEncoderAdapter;

@Configuration
public class AuthSecurityConfig extends AbstractInfrastructureConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BcryptPasswordEncoderAdapter(new BCryptPasswordEncoder());
    }

}
