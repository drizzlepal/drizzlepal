package com.drizzlepal.domains.auth.infrastructure.controller.response;

import java.time.LocalDateTime;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class UserInfraResultTest {

    @Test
    void constructor_shouldExposeAllFields() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 8, 12, 10, 0);
        LocalDateTime updatedAt = LocalDateTime.of(2026, 8, 12, 11, 0);
        Set<String> roleIds = Set.of("role-1");

        TestIo.input("id", "user-1");
        UserInfraResult result = new UserInfraResult("user-1", "testuser", "user@test.com", "13800000000", "ACTIVE",
                roleIds, "admin", "owner", createdAt, updatedAt, true);
        TestIo.output("id", result.getId());

        assertEquals("user-1", result.getId());
        assertEquals("testuser", result.getUsername());
        assertEquals("user@test.com", result.getEmail());
        assertEquals("13800000000", result.getMobile());
        assertEquals("ACTIVE", result.getStatus());
        assertEquals(roleIds, result.getRoleIds());
        assertEquals("admin", result.getCreatedBy());
        assertEquals("owner", result.getUpdatedBy());
        assertEquals(createdAt, result.getCreatedAt());
        assertEquals(updatedAt, result.getUpdatedAt());
        assertEquals(true, result.isBuiltIn());
    }

    @Test
    void defaultConstructor_shouldHaveNullDefaults() {
        TestIo.input("call", "defaultConstructor");
        UserInfraResult result = new UserInfraResult();
        TestIo.output("idNull", result.getId() == null);

        assertNull(result.getId());
        assertNull(result.getUsername());
        assertEquals(false, result.isBuiltIn());
    }

}
