package com.drizzlepal.domains.auth.infrastructure.security;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.auth.domain.port.IdentifierGenerator;

@Component
public class UuidIdentifierGenerator implements IdentifierGenerator {

    @Override
    public String generate() {
        return UUID.randomUUID().toString().replace("-", "");
    }

}
