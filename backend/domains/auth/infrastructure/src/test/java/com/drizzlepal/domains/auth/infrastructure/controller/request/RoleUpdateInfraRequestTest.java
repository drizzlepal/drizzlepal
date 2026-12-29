package com.drizzlepal.domains.auth.infrastructure.controller.request;

import java.util.Set;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class RoleUpdateInfraRequestTest {

    @Test
    void gettersAndSetters_shouldRoundTripAllFields() {
        RoleUpdateInfraRequest request = new RoleUpdateInfraRequest();
        request.setName("新角色名");
        request.setPermissionIds(Set.of("perm-2"));

        TestIo.input("name", request.getName());

        assertEquals("新角色名", request.getName());
        assertEquals(Set.of("perm-2"), request.getPermissionIds());
    }

    @Test
    void defaults_shouldBeNull() {
        RoleUpdateInfraRequest request = new RoleUpdateInfraRequest();

        TestIo.input("name", request.getName());

        assertNull(request.getName());
        assertNull(request.getPermissionIds());
    }

}
