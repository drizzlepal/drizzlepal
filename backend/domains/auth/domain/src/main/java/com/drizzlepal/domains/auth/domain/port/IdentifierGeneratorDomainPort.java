package com.drizzlepal.domains.auth.domain.port;

import com.drizzlepal.domains.common.domain.port.DomainPort;

public interface IdentifierGeneratorDomainPort extends DomainPort {

    String generate();

}
