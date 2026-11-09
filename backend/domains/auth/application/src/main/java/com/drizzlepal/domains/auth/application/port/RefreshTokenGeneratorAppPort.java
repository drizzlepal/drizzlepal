package com.drizzlepal.domains.auth.application.port;

import com.drizzlepal.domains.common.application.port.ApplicationPort;

public interface RefreshTokenGeneratorAppPort extends ApplicationPort {

    /** 生成。 */
    String generate();

}
