package com.drizzlepal.domains.port.application.port;

import java.util.Optional;

import com.drizzlepal.domains.common.application.port.ApplicationPort;
import com.drizzlepal.domains.port.domain.port.PortDomainPort;

public interface PortTypeRegistryAppPort extends ApplicationPort {

    /** 按编码查询端口。 */
    Optional<PortDomainPort> findByCode(String code);

}
