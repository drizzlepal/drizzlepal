package com.drizzlepal.domains.tag.application.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class TagCategoryNodeAppDtoDomainValueObjTest implements ApplicationDto {

    @Test
    void shouldConstructAndReturnGetters() {
        LocalDateTime created = LocalDateTime.of(2026, 1, 1, 0, 0);
        LocalDateTime updated = LocalDateTime.of(2026, 1, 2, 0, 0);
        TagCategoryNodeAppDto dto = new TagCategoryNodeAppDto(
                "cat-1", "心内科", "cat-0", 3, "心血管内科", "admin", "admin",
                created, updated, true, List.of());
        TestIo.input("id", "cat-1");
        TestIo.output("name", dto.getName());
        assertEquals("cat-1", dto.getId());
        assertEquals("心内科", dto.getName());
        assertEquals("cat-0", dto.getParentId());
        assertEquals(3, dto.getSort());
        assertEquals("心血管内科", dto.getDescription());
        assertEquals("admin", dto.getCreatedBy());
        assertEquals("admin", dto.getUpdatedBy());
        assertEquals(created, dto.getCreatedAt());
        assertEquals(updated, dto.getUpdatedAt());
        assertTrue(dto.isBuiltIn());
        assertEquals(0, dto.getChildren().size());
    }

}
