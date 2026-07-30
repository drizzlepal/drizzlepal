package com.drizzlepal.domains.auth.application.port;

import com.drizzlepal.domains.auth.application.model.AccessTokenPayload;

public interface AccessTokenCodec {

    String issue(AccessTokenPayload payload);

    AccessTokenPayload decode(String token);

}
