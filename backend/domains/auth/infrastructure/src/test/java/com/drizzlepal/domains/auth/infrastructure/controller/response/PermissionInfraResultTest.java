package com.drizzlepal.domains.auth.infrastructure.controller.response;

import java.time.LocalDateTime;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PermissionInfraResultTest {

    @Test
    void constructor_shouldExposeAllFields() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 8, 12, 10, 0);
        LocalDateTime updatedAt = LocalDateTime.of(2026, 8, 12, 11, 0);
        Set<String> resourceIds = Set.of("res-1");

        TestIo.input("id", "perm-1");
        PermissionInfraResult result = new PermissionInfraResult("perm-1", "权限名", resourceIds, "admin", "owner",
                createdAt, updatedAt, true);
        TestIo.output("id", result.getId());

        assertEquals("perm-1", result.getId());
        assertEquals("权限名", result.getName());
        assertEquals(resourceIds, result.getResourceIds());
        assertEquals("admin", result.getCreatedBy());
        assertEquals("owner", result.getUpdatedBy());
        assertEquals(createdAt, result.getCreatedAt());
        assertEquals(updatedAt, result.getUpdatedAt());
        assertEquals(true, result.isBuiltIn());
    }

    @Test
    void defaultConstructor_and_setters_shouldRoundTrip() {
        TestIo.input("call", "defaultConstructor");
        PermissionInfraResult result = new PermissionInfraResult();
        TestIo.output("idNull", result.getId() == null);

        assertNull(result.getId());
        assertNull(result.getName());
        assertEquals(false, result.isBuiltIn());

        result.setId("perm-2");
        result.setName("权限2");
        TestIo.output("newId", result.getId());

        assertEquals("perm-2", result.getId());
        assertEquals("权限2", result.getName());
    }

}
