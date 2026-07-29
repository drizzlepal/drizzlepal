package com.drizzlepal.domains.auth.domain.port;

import com.drizzlepal.domains.auth.domain.model.AccessTokenPayload;

public interface AccessTokenCodec {

    String issue(AccessTokenPayload payload);

    AccessTokenPayload decode(String token);

}
