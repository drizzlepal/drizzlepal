package com.drizzlepal.domains.tag.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.tag.application.port.TagAuthorizationAppPort;

@Component
public class AuthTagAuthorizationInfraPort implements TagAuthorizationAppPort, InfrastructurePort {

}
