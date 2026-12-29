package com.drizzlepal.domains.auth.infrastructure.controller.response;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ResourceInfraResultTest {

    @Test
    void constructor_shouldExposeAllFields() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 8, 12, 10, 0);
        LocalDateTime updatedAt = LocalDateTime.of(2026, 8, 12, 11, 0);

        TestIo.input("id", "res-1");
        ResourceInfraResult result = new ResourceInfraResult("res-1", "API", "资源名", "admin", "owner",
                createdAt, updatedAt, true, "tag-1");
        TestIo.output("id", result.getId());

        assertEquals("res-1", result.getId());
        assertEquals("API", result.getType());
        assertEquals("资源名", result.getName());
        assertEquals("admin", result.getCreatedBy());
        assertEquals("owner", result.getUpdatedBy());
        assertEquals(createdAt, result.getCreatedAt());
        assertEquals(updatedAt, result.getUpdatedAt());
        assertEquals(true, result.isBuiltIn());
        assertEquals("tag-1", result.getTagId());
    }

    @Test
    void defaultConstructor_and_setters_shouldRoundTrip() {
        TestIo.input("call", "defaultConstructor");
        ResourceInfraResult result = new ResourceInfraResult();
        TestIo.output("idNull", result.getId() == null);

        assertNull(result.getId());
        assertNull(result.getType());
        assertEquals(false, result.isBuiltIn());

        result.setId("res-2");
        result.setType("MENU");
        result.setTagId("tag-2");
        TestIo.output("newId", result.getId());

        assertEquals("res-2", result.getId());
        assertEquals("MENU", result.getType());
        assertEquals("tag-2", result.getTagId());
    }

}
