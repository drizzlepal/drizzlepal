package com.drizzlepal.domains.tag.infrastructure.controller.response;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class TagInfraResultTest {

    @Test
    void constructor_shouldHandleNullCategoryIdsAndAliases() {
        TagInfraResult result = new TagInfraResult("t1", "Java", "java", null, "#fff000",
                "desc", null, 3, "admin", "admin",
                LocalDateTime.of(2026, 8, 12, 10, 0), LocalDateTime.of(2026, 8, 12, 11, 0), false);

        TestIo.input("categoryIdsNull", result.getCategoryIds());
        TestIo.input("aliasesNull", result.getAliases());

        assertTrue(result.getCategoryIds().isEmpty());
        assertTrue(result.getAliases().isEmpty());
        assertEquals("t1", result.getId());
        assertEquals(3, result.getUsageCount());

        TestIo.output("nullCollectionsHandled", true);
    }

    @Test
    void constructor_shouldCopyNonNullLists() {
        List<String> cats = List.of("c1");
        List<String> aliases = List.of("a1");
        TagInfraResult result = new TagInfraResult("t1", "Java", "java", cats, "#fff000",
                "desc", aliases, 3, "admin", "admin",
                LocalDateTime.of(2026, 8, 12, 10, 0), LocalDateTime.of(2026, 8, 12, 11, 0), true);

        TestIo.input("categoryIds", result.getCategoryIds());
        TestIo.input("aliases", result.getAliases());

        assertEquals(cats, result.getCategoryIds());
        assertEquals(aliases, result.getAliases());
        assertTrue(result.isBuiltIn());

        TestIo.output("nonNullCollectionsCopied", true);
    }

    @Test
    void constructor_shouldExposeAllFields() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 8, 12, 10, 0);
        LocalDateTime updatedAt = LocalDateTime.of(2026, 8, 12, 11, 0);
        List<String> cats = List.of("c1");
        List<String> aliases = List.of("a1");

        TagInfraResult result = new TagInfraResult("t1", "Java", "java", cats, "#fff000", "desc", aliases, 3,
                "admin", "owner", createdAt, updatedAt, true);

        TestIo.input("id", "t1");
        TestIo.output("name", result.getName());

        assertEquals("t1", result.getId());
        assertEquals("Java", result.getName());
        assertEquals("java", result.getSlug());
        assertEquals(cats, result.getCategoryIds());
        assertEquals("#fff000", result.getColor());
        assertEquals("desc", result.getDescription());
        assertEquals(aliases, result.getAliases());
        assertEquals(3, result.getUsageCount());
        assertEquals("admin", result.getCreatedBy());
        assertEquals("owner", result.getUpdatedBy());
        assertEquals(createdAt, result.getCreatedAt());
        assertEquals(updatedAt, result.getUpdatedAt());
        assertTrue(result.isBuiltIn());
    }
}
