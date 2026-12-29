package com.drizzlepal.domains.auth.infrastructure.controller.request;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class LoginInfraRequestTest {

    @Test
    void gettersAndSetters_shouldRoundTripAllFields() {
        LoginInfraRequest request = new LoginInfraRequest();
        request.setIdentifier("testuser");
        request.setPassword("pass123");
        request.setDeviceType("web");
        request.setDeviceId("device-1");

        TestIo.input("identifier", request.getIdentifier());
        TestIo.output("deviceType", request.getDeviceType());

        assertEquals("testuser", request.getIdentifier());
        assertEquals("pass123", request.getPassword());
        assertEquals("web", request.getDeviceType());
        assertEquals("device-1", request.getDeviceId());
    }

    @Test
    void defaults_shouldBeNull() {
        LoginInfraRequest request = new LoginInfraRequest();

        TestIo.input("identifier", request.getIdentifier());

        assertNull(request.getIdentifier());
        assertNull(request.getPassword());
        assertNull(request.getDeviceType());
        assertNull(request.getDeviceId());
    }

}
