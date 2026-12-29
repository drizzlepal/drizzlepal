package com.drizzlepal.domains.auth.infrastructure.controller.request;

import java.util.Set;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PermissionCreateInfraRequestTest {

    @Test
    void gettersAndSetters_shouldRoundTripAllFields() {
        PermissionCreateInfraRequest request = new PermissionCreateInfraRequest();
        request.setId("perm-1");
        request.setName("权限名");
        request.setResourceIds(Set.of("res-1"));

        TestIo.input("id", request.getId());
        TestIo.output("name", request.getName());

        assertEquals("perm-1", request.getId());
        assertEquals("权限名", request.getName());
        assertEquals(Set.of("res-1"), request.getResourceIds());
    }

    @Test
    void defaults_shouldBeNull() {
        PermissionCreateInfraRequest request = new PermissionCreateInfraRequest();

        TestIo.input("id", request.getId());

        assertNull(request.getId());
        assertNull(request.getName());
        assertNull(request.getResourceIds());
    }

}
