package com.drizzlepal.domains.auth.application.model;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AuthTokenPolicyTest {

    @Test
    void constructorAndGetters() {
        Duration accessTtl = Duration.ofMinutes(30);
        Duration refreshTtl = Duration.ofDays(7);
        Duration sessionTtl = Duration.ofDays(30);
        AuthTokenPolicy policy = new AuthTokenPolicy(accessTtl, refreshTtl, sessionTtl);
        assertEquals(accessTtl, policy.getAccessTokenTtl());
        assertEquals(refreshTtl, policy.getRefreshTokenTtl());
        assertEquals(sessionTtl, policy.getSessionTtl());
    }

}
