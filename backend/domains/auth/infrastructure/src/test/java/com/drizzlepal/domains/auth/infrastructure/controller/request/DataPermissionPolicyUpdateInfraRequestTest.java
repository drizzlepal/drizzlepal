package com.drizzlepal.domains.auth.infrastructure.controller.request;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class DataPermissionPolicyUpdateInfraRequestTest {

    @Test
    void gettersAndSetters_shouldRoundTripAllFields() {
        DataPermissionPolicyUpdateInfraRequest request = new DataPermissionPolicyUpdateInfraRequest();
        request.setRoleId("role-1");
        request.setResourceId("res-1");
        request.setScopeType("SELF");
        request.setScopeValues(List.of("val-1"));

        TestIo.input("roleId", request.getRoleId());
        TestIo.output("scopeType", request.getScopeType());

        assertEquals("role-1", request.getRoleId());
        assertEquals("res-1", request.getResourceId());
        assertEquals("SELF", request.getScopeType());
        assertEquals(List.of("val-1"), request.getScopeValues());
    }

    @Test
    void defaults_shouldBeNull() {
        DataPermissionPolicyUpdateInfraRequest request = new DataPermissionPolicyUpdateInfraRequest();

        TestIo.input("roleId", request.getRoleId());

        assertNull(request.getRoleId());
        assertNull(request.getResourceId());
        assertNull(request.getScopeType());
        assertNull(request.getScopeValues());
    }

}
