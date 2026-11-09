package com.drizzlepal.domains.auth.application.port;

import com.drizzlepal.domains.common.application.port.ApplicationPort;

public interface RefreshTokenHasherAppPort extends ApplicationPort {

    /** 哈希。 */
    String hash(String token);

}
