package com.drizzlepal.domains.auth.infrastructure.port;
import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.auth.domain.port.IdentifierGeneratorDomainPort;

@Component
public  class UuidIdentifierGeneratorInfraPort implements IdentifierGeneratorDomainPort, InfrastructurePort {

    @Override
    public String generate() {
        return UUID.randomUUID().toString().replace("-", "");
    }

}
