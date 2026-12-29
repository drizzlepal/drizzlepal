package com.drizzlepal.domains.auth.infrastructure.controller.response;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AuthInfoInfraResultTest {

    @Test
    void constructor_shouldExposeAllFields() {
        List<String> roleIds = List.of("role-1");
        List<String> permIds = List.of("perm-1");
        List<String> resourceIds = List.of("res-1");

        TestIo.input("userId", "user-1");
        AuthInfoInfraResult result = new AuthInfoInfraResult("user-1", "testuser", "session-1", roleIds, permIds,
                resourceIds);
        TestIo.output("userId", result.getUserId());

        assertEquals("user-1", result.getUserId());
        assertEquals("testuser", result.getUsername());
        assertEquals("session-1", result.getSessionId());
        assertEquals(roleIds, result.getRoleIds());
        assertEquals(permIds, result.getPermissionIds());
        assertEquals(resourceIds, result.getResourceIds());
    }

    @Test
    void defaultConstructor_shouldHaveNullDefaults() {
        TestIo.input("call", "defaultConstructor");
        AuthInfoInfraResult result = new AuthInfoInfraResult();
        TestIo.output("userIdNull", result.getUserId() == null);

        assertNull(result.getUserId());
        assertNull(result.getUsername());
    }

}
