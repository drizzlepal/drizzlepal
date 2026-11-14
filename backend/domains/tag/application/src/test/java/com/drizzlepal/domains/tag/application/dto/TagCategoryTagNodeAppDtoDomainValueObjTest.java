package com.drizzlepal.domains.tag.application.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class TagCategoryTagNodeAppDtoDomainValueObjTest implements ApplicationDto {

    @Test
    void shouldConstructAndReturnGetters() {
        TagCategoryTagNodeAppDto dto = new TagCategoryTagNodeAppDto(
                "cat-1", "心内科", null, 1, "心血管内科", "admin", "admin",
                null, null, false, List.of(), List.of());
        TestIo.input("id", "cat-1");
        TestIo.output("name", dto.getName());
        assertEquals("cat-1", dto.getId());
        assertEquals("心内科", dto.getName());
        assertNull(dto.getParentId());
        assertEquals(1, dto.getSort());
        assertEquals("心血管内科", dto.getDescription());
        assertEquals("admin", dto.getCreatedBy());
        assertEquals("admin", dto.getUpdatedBy());
        assertNull(dto.getCreatedAt());
        assertNull(dto.getUpdatedAt());
        assertFalse(dto.isBuiltIn());
        assertEquals(0, dto.getChildren().size());
        assertEquals(0, dto.getTags().size());
    }

    @Test
    void shouldConstructWithBuiltInAndTimestamps() {
        LocalDateTime created = LocalDateTime.of(2026, 1, 1, 10, 0);
        LocalDateTime updated = LocalDateTime.of(2026, 1, 2, 10, 0);
        TagCategoryTagNodeAppDto dto = new TagCategoryTagNodeAppDto(
                "cat-1", "心内科", "cat-0", 2, "心血管内科", "admin", "admin",
                created, updated, true, List.of(), List.of());
        TestIo.input("id", "cat-1");
        TestIo.output("name", dto.getName());
        assertTrue(dto.isBuiltIn());
        assertEquals("cat-0", dto.getParentId());
        assertEquals(2, dto.getSort());
        assertEquals(created, dto.getCreatedAt());
        assertEquals(updated, dto.getUpdatedAt());
    }

}
