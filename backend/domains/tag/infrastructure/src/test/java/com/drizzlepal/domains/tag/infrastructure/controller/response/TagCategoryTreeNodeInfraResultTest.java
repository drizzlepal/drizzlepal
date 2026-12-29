package com.drizzlepal.domains.tag.infrastructure.controller.response;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TagCategoryTreeNodeInfraResultTest {

    @Test
    void constructor_shouldExposeAllFields() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 8, 12, 10, 0);
        LocalDateTime updatedAt = LocalDateTime.of(2026, 8, 12, 11, 0);
        TagCategoryTreeNodeInfraResult child = new TagCategoryTreeNodeInfraResult("cat-2", "子类", "cat-1", 1, "子描述",
                "admin", "admin", createdAt, updatedAt, false, List.of());

        TestIo.input("id", "cat-2");
        TagCategoryTreeNodeInfraResult node = new TagCategoryTreeNodeInfraResult("cat-1", "根类", null, 2, "根描述",
                "admin", "owner", createdAt, updatedAt, true, List.of(child));
        TestIo.output("id", node.getId());
        TestIo.output("childrenSize", node.getChildren().size());

        assertEquals("cat-1", node.getId());
        assertEquals("根类", node.getName());
        assertEquals(null, node.getParentId());
        assertEquals(2, node.getSort());
        assertEquals("根描述", node.getDescription());
        assertEquals("admin", node.getCreatedBy());
        assertEquals("owner", node.getUpdatedBy());
        assertEquals(createdAt, node.getCreatedAt());
        assertEquals(updatedAt, node.getUpdatedAt());
        assertTrue(node.isBuiltIn());
        assertEquals(1, node.getChildren().size());
        assertEquals("cat-2", node.getChildren().get(0).getId());
    }

}
