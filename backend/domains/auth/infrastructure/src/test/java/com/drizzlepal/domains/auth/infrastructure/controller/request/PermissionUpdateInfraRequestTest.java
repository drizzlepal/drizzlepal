package com.drizzlepal.domains.auth.infrastructure.controller.request;

import java.util.Set;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PermissionUpdateInfraRequestTest {

    @Test
    void gettersAndSetters_shouldRoundTripAllFields() {
        PermissionUpdateInfraRequest request = new PermissionUpdateInfraRequest();
        request.setName("新权限名");
        request.setResourceIds(Set.of("res-2"));

        TestIo.input("name", request.getName());

        assertEquals("新权限名", request.getName());
        assertEquals(Set.of("res-2"), request.getResourceIds());
    }

    @Test
    void defaults_shouldBeNull() {
        PermissionUpdateInfraRequest request = new PermissionUpdateInfraRequest();

        TestIo.input("name", request.getName());

        assertNull(request.getName());
        assertNull(request.getResourceIds());
    }

}
