package com.drizzlepal.domains.port.application.port;

import java.util.Optional;

import com.drizzlepal.domains.common.application.port.ApplicationPort;
import com.drizzlepal.domains.port.domain.port.PortDomainPort;

public interface PortTypeRegistryAppPort extends ApplicationPort {

    Optional<PortDomainPort> findByCode(String code);

}
