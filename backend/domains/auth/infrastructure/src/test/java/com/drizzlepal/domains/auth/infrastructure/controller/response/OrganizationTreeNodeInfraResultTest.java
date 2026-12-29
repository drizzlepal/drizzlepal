package com.drizzlepal.domains.auth.infrastructure.controller.response;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class OrganizationTreeNodeInfraResultTest {

    @Test
    void constructor_shouldExposeAllFields() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 8, 12, 10, 0);
        LocalDateTime updatedAt = LocalDateTime.of(2026, 8, 12, 11, 0);
        List<String> tagIds = List.of("tag-1");
        OrganizationTreeNodeInfraResult child = new OrganizationTreeNodeInfraResult("org-2", "子组", "org-1", 1,
                "ENABLED", "子描述", List.of(), "admin", "owner", createdAt, updatedAt, List.of());

        TestIo.input("id", "org-1");
        OrganizationTreeNodeInfraResult node = new OrganizationTreeNodeInfraResult("org-1", "根组", null, 2, "ENABLED",
                "根描述", tagIds, "admin", "owner", createdAt, updatedAt, List.of(child));
        TestIo.output("id", node.getId());
        TestIo.output("childrenSize", node.getChildren().size());

        assertEquals("org-1", node.getId());
        assertEquals("根组", node.getName());
        assertEquals(null, node.getParentId());
        assertEquals(Integer.valueOf(2), node.getSort());
        assertEquals("ENABLED", node.getStatus());
        assertEquals("根描述", node.getDescription());
        assertEquals(tagIds, node.getTagIds());
        assertEquals("admin", node.getCreatedBy());
        assertEquals("owner", node.getUpdatedBy());
        assertEquals(createdAt, node.getCreatedAt());
        assertEquals(updatedAt, node.getUpdatedAt());
        assertEquals(1, node.getChildren().size());
        assertEquals("org-2", node.getChildren().get(0).getId());
    }

    @Test
    void defaultConstructor_and_setters_shouldRoundTrip() {
        TestIo.input("call", "defaultConstructor");
        OrganizationTreeNodeInfraResult node = new OrganizationTreeNodeInfraResult();
        TestIo.output("idNull", node.getId() == null);

        assertNull(node.getId());
        assertNull(node.getName());
        assertNull(node.getSort());
        assertNull(node.getChildren());

        node.setId("org-3");
        node.setName("组3");
        node.setSort(5);
        node.setStatus("DISABLED");
        node.setTagIds(List.of("tag-a"));
        TestIo.output("newId", node.getId());

        assertEquals("org-3", node.getId());
        assertEquals("组3", node.getName());
        assertEquals(Integer.valueOf(5), node.getSort());
        assertEquals("DISABLED", node.getStatus());
        assertEquals(List.of("tag-a"), node.getTagIds());
    }

}
