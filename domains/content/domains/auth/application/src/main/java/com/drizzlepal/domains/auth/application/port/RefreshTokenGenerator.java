package com.drizzlepal.domains.auth.application.port;

import com.drizzlepal.domains.common.application.port.ApplicationPort;

public interface RefreshTokenGenerator extends ApplicationPort {

    String generate();

}
