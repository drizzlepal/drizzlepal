package com.drizzlepal.domains.tag.infrastructure.controller.response;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TagCategoryInfraResultTest {

    @Test
    void constructor_shouldExposeAllFields() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 8, 12, 10, 0);
        LocalDateTime updatedAt = LocalDateTime.of(2026, 8, 12, 11, 0);

        TestIo.input("id", "cat-1");
        TagCategoryInfraResult result = new TagCategoryInfraResult("cat-1", "后端", null, 2, "描述", "admin", "owner",
                createdAt, updatedAt, true);
        TestIo.output("id", result.getId());
        TestIo.output("sort", result.getSort());

        assertEquals("cat-1", result.getId());
        assertEquals("后端", result.getName());
        assertEquals(null, result.getParentId());
        assertEquals(2, result.getSort());
        assertEquals("描述", result.getDescription());
        assertEquals("admin", result.getCreatedBy());
        assertEquals("owner", result.getUpdatedBy());
        assertEquals(createdAt, result.getCreatedAt());
        assertEquals(updatedAt, result.getUpdatedAt());
        assertTrue(result.isBuiltIn());
    }

}
