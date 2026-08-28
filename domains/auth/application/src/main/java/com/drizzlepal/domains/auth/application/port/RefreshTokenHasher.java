package com.drizzlepal.domains.auth.application.port;

import com.drizzlepal.domains.common.application.port.ApplicationPort;

public interface RefreshTokenHasher extends ApplicationPort {

    String hash(String token);

}
