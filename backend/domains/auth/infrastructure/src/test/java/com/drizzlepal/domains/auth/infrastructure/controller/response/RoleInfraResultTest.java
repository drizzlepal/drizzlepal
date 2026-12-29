package com.drizzlepal.domains.auth.infrastructure.controller.response;

import java.time.LocalDateTime;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class RoleInfraResultTest {

    @Test
    void constructor_shouldExposeAllFields() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 8, 12, 10, 0);
        LocalDateTime updatedAt = LocalDateTime.of(2026, 8, 12, 11, 0);
        Set<String> permIds = Set.of("perm-1");

        TestIo.input("id", "role-1");
        RoleInfraResult result = new RoleInfraResult("role-1", "角色名", "ENABLED", permIds, "admin", "owner",
                createdAt, updatedAt, true);
        TestIo.output("id", result.getId());

        assertEquals("role-1", result.getId());
        assertEquals("角色名", result.getName());
        assertEquals("ENABLED", result.getStatus());
        assertEquals(permIds, result.getPermissionIds());
        assertEquals("admin", result.getCreatedBy());
        assertEquals("owner", result.getUpdatedBy());
        assertEquals(createdAt, result.getCreatedAt());
        assertEquals(updatedAt, result.getUpdatedAt());
        assertEquals(true, result.isBuiltIn());
    }

    @Test
    void defaultConstructor_and_setters_shouldRoundTrip() {
        TestIo.input("call", "defaultConstructor");
        RoleInfraResult result = new RoleInfraResult();
        TestIo.output("idNull", result.getId() == null);

        assertNull(result.getId());
        assertNull(result.getName());
        assertNull(result.getStatus());
        assertEquals(false, result.isBuiltIn());

        result.setId("role-2");
        result.setName("角色2");
        result.setStatus("DISABLED");
        TestIo.output("newId", result.getId());

        assertEquals("role-2", result.getId());
        assertEquals("角色2", result.getName());
        assertEquals("DISABLED", result.getStatus());
    }

}
