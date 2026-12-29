package com.drizzlepal.domains.auth.infrastructure.controller.request;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class RefreshTokenInfraRequestTest {

    @Test
    void gettersAndSetters_shouldRoundTripAllFields() {
        RefreshTokenInfraRequest request = new RefreshTokenInfraRequest();
        request.setRefreshToken("refresh-token-abc");

        TestIo.input("refreshToken", request.getRefreshToken());

        assertEquals("refresh-token-abc", request.getRefreshToken());
    }

    @Test
    void defaults_shouldBeNull() {
        RefreshTokenInfraRequest request = new RefreshTokenInfraRequest();

        TestIo.input("refreshToken", request.getRefreshToken());

        assertNull(request.getRefreshToken());
    }

}
