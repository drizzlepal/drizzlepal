package com.drizzlepal.domains.auth.domain.port;

import com.drizzlepal.domains.common.domain.port.DomainPort;

/** 标识符生成端口。 */
public interface IdentifierGeneratorDomainPort extends DomainPort {

    /** 生成唯一标识符。 */
    String generate();

}
