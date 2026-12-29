package com.drizzlepal.domains.auth.infrastructure.controller.response;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class OrganizationInfraResultTest {

    @Test
    void constructor_shouldExposeAllFields() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 8, 12, 10, 0);
        LocalDateTime updatedAt = LocalDateTime.of(2026, 8, 12, 11, 0);

        TestIo.input("id", "org-1");
        OrganizationInfraResult result = new OrganizationInfraResult("org-1", "组织名", null, 2, "ENABLED", "描述",
                List.of("tag-1"), "admin", "owner", createdAt, updatedAt);
        TestIo.output("id", result.getId());
        TestIo.output("sort", result.getSort());

        assertEquals("org-1", result.getId());
        assertEquals("组织名", result.getName());
        assertEquals(null, result.getParentId());
        assertEquals(Integer.valueOf(2), result.getSort());
        assertEquals("ENABLED", result.getStatus());
        assertEquals("描述", result.getDescription());
        assertEquals(List.of("tag-1"), result.getTagIds());
        assertEquals("admin", result.getCreatedBy());
        assertEquals("owner", result.getUpdatedBy());
        assertEquals(createdAt, result.getCreatedAt());
        assertEquals(updatedAt, result.getUpdatedAt());
    }

    @Test
    void defaultConstructor_and_setters_shouldRoundTrip() {
        TestIo.input("call", "defaultConstructor");
        OrganizationInfraResult result = new OrganizationInfraResult();
        TestIo.output("idNull", result.getId() == null);

        assertNull(result.getId());
        assertNull(result.getName());
        assertNull(result.getSort());

        result.setId("org-2");
        result.setName("组织2");
        result.setSort(3);
        result.setParentId("org-root");
        result.setStatus("DISABLED");
        result.setDescription("新描述");
        result.setTagIds(List.of("tag-a"));
        result.setCreatedBy("creator");
        result.setUpdatedBy("updater");
        result.setCreatedAt(LocalDateTime.of(2026, 1, 1, 10, 0));
        result.setUpdatedAt(LocalDateTime.of(2026, 1, 2, 10, 0));
        TestIo.output("newId", result.getId());

        assertEquals("org-2", result.getId());
        assertEquals("组织2", result.getName());
        assertEquals(Integer.valueOf(3), result.getSort());
        assertEquals("org-root", result.getParentId());
        assertEquals("DISABLED", result.getStatus());
        assertEquals("新描述", result.getDescription());
        assertEquals(List.of("tag-a"), result.getTagIds());
        assertEquals("creator", result.getCreatedBy());
        assertEquals("updater", result.getUpdatedBy());
        assertEquals(LocalDateTime.of(2026, 1, 1, 10, 0), result.getCreatedAt());
        assertEquals(LocalDateTime.of(2026, 1, 2, 10, 0), result.getUpdatedAt());
    }

}
