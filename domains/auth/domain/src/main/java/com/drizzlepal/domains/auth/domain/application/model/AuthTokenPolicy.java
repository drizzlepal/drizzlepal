package com.drizzlepal.domains.auth.domain.application.model;

import java.time.Duration;

public class AuthTokenPolicy {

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
