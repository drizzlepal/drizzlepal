package com.drizzlepal.domains.auth.application.model;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

import java.time.Duration;

public class AuthTokenPolicy extends AbstractDomainValueObject {

    private final Duration accessTokenTtl;

    private final Duration refreshTokenTtl;

    private final Duration sessionTtl;

    public AuthTokenPolicy(Duration accessTokenTtl, Duration refreshTokenTtl, Duration sessionTtl) {
        this.accessTokenTtl = accessTokenTtl;
        this.refreshTokenTtl = refreshTokenTtl;
        this.sessionTtl = sessionTtl;
    }

    public Duration getAccessTokenTtl() {
        return accessTokenTtl;
    }

    public Duration getRefreshTokenTtl() {
        return refreshTokenTtl;
    }

    public Duration getSessionTtl() {
        return sessionTtl;
    }

}
