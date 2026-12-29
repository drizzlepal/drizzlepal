package com.drizzlepal.domains.auth.infrastructure.controller.request;

import java.util.Set;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class RoleCreateInfraRequestTest {

    @Test
    void gettersAndSetters_shouldRoundTripAllFields() {
        RoleCreateInfraRequest request = new RoleCreateInfraRequest();
        request.setId("role-1");
        request.setName("角色名");
        request.setPermissionIds(Set.of("perm-1"));

        TestIo.input("id", request.getId());
        TestIo.output("name", request.getName());

        assertEquals("role-1", request.getId());
        assertEquals("角色名", request.getName());
        assertEquals(Set.of("perm-1"), request.getPermissionIds());
    }

    @Test
    void defaults_shouldBeNullForOptionalFields() {
        RoleCreateInfraRequest request = new RoleCreateInfraRequest();

        TestIo.input("id", request.getId());

        assertNull(request.getId());
        assertNull(request.getName());
        assertNull(request.getPermissionIds());
    }

}
