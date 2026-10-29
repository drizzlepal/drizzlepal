package com.drizzlepal.domains.auth.application.model;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class AuthTokenPolicyTest {

    @Test
    void constructorAndGetters() {
        Duration accessTtl = Duration.ofMinutes(30);
        Duration refreshTtl = Duration.ofDays(7);
        Duration sessionTtl = Duration.ofDays(30);
        AuthTokenPolicyAppModel policy = new AuthTokenPolicyAppModel(accessTtl, refreshTtl, sessionTtl);
        TestIo.input("accessTtl", accessTtl);
        TestIo.input("refreshTtl", refreshTtl);
        TestIo.input("sessionTtl", sessionTtl);
        TestIo.output("accessTokenTtl", policy.getAccessTokenTtl());
        TestIo.output("refreshTokenTtl", policy.getRefreshTokenTtl());
        TestIo.output("sessionTtl", policy.getSessionTtl());
        assertEquals(accessTtl, policy.getAccessTokenTtl());
        assertEquals(refreshTtl, policy.getRefreshTokenTtl());
        assertEquals(sessionTtl, policy.getSessionTtl());
    }

}
