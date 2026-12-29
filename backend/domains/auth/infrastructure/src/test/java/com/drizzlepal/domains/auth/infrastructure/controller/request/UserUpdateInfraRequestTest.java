package com.drizzlepal.domains.auth.infrastructure.controller.request;

import java.util.Set;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class UserUpdateInfraRequestTest {

    @Test
    void gettersAndSetters_shouldRoundTripAllFields() {
        UserUpdateInfraRequest request = new UserUpdateInfraRequest();
        request.setEmail("new@test.com");
        request.setMobile("13900000000");
        request.setRoleIds(Set.of("role-2"));

        TestIo.input("email", request.getEmail());

        assertEquals("new@test.com", request.getEmail());
        assertEquals("13900000000", request.getMobile());
        assertEquals(Set.of("role-2"), request.getRoleIds());
    }

    @Test
    void defaults_shouldBeNull() {
        UserUpdateInfraRequest request = new UserUpdateInfraRequest();

        TestIo.input("email", request.getEmail());

        assertNull(request.getEmail());
        assertNull(request.getMobile());
        assertNull(request.getRoleIds());
    }

}
