package com.drizzlepal.domains.auth.infrastructure.port;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.auth.domain.port.IdentifierGeneratorDomainPort;

@Component
public class UuidIdentifierGenerator implements IdentifierGeneratorDomainPort {

    @Override
    public String generate() {
        return UUID.randomUUID().toString().replace("-", "");
    }

}
