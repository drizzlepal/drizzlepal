package com.drizzlepal.domains.auth.infrastructure.controller.request;

import java.util.Set;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class UserCreateInfraRequestTest {

    @Test
    void gettersAndSetters_shouldRoundTripAllFields() {
        UserCreateInfraRequest request = new UserCreateInfraRequest();
        request.setId("user-1");
        request.setUsername("testuser");
        request.setPassword("pass123");
        request.setEmail("user@test.com");
        request.setMobile("13800000000");
        request.setRoleIds(Set.of("role-1"));

        TestIo.input("id", request.getId());
        TestIo.output("username", request.getUsername());

        assertEquals("user-1", request.getId());
        assertEquals("testuser", request.getUsername());
        assertEquals("pass123", request.getPassword());
        assertEquals("user@test.com", request.getEmail());
        assertEquals("13800000000", request.getMobile());
        assertEquals(Set.of("role-1"), request.getRoleIds());
    }

    @Test
    void defaults_shouldBeNull() {
        UserCreateInfraRequest request = new UserCreateInfraRequest();

        TestIo.input("id", request.getId());

        assertNull(request.getId());
        assertNull(request.getUsername());
        assertNull(request.getPassword());
        assertNull(request.getEmail());
        assertNull(request.getMobile());
        assertNull(request.getRoleIds());
    }

}
