package com.drizzlepal.domains.port.application.port;

import java.util.Optional;

import com.drizzlepal.domains.common.application.port.ApplicationPort;
import com.drizzlepal.domains.port.domain.port.Port;

public interface PortTypeRegistryAppPort extends ApplicationPort {

    Optional<Port> findByCode(String code);

}
