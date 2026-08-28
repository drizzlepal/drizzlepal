package com.drizzlepal.domains.auth.domain.port;

import com.drizzlepal.domains.common.domain.port.DomainPort;

public interface IdentifierGenerator extends DomainPort {

    String generate();

}
