package com.drizzlepal.domains.auth.infrastructure.controller.request;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class DataPermissionPolicyCreateInfraRequestTest {

    @Test
    void gettersAndSetters_shouldRoundTripAllFields() {
        DataPermissionPolicyCreateInfraRequest request = new DataPermissionPolicyCreateInfraRequest();
        request.setId("policy-1");
        request.setRoleId("role-1");
        request.setResourceId("res-1");
        request.setScopeType("ALL");
        request.setScopeValues(List.of("val-1"));

        TestIo.input("id", request.getId());
        TestIo.output("scopeType", request.getScopeType());

        assertEquals("policy-1", request.getId());
        assertEquals("role-1", request.getRoleId());
        assertEquals("res-1", request.getResourceId());
        assertEquals("ALL", request.getScopeType());
        assertEquals(List.of("val-1"), request.getScopeValues());
    }

    @Test
    void defaults_shouldBeNullForOptionalFields() {
        DataPermissionPolicyCreateInfraRequest request = new DataPermissionPolicyCreateInfraRequest();

        TestIo.input("id", request.getId());

        assertNull(request.getId());
        assertNull(request.getRoleId());
        assertNull(request.getResourceId());
        assertNull(request.getScopeType());
        assertNull(request.getScopeValues());
    }

}
