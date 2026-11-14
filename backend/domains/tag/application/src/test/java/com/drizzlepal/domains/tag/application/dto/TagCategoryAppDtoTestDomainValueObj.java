package com.drizzlepal.domains.tag.application.dto;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class TagCategoryAppDtoTestDomainValueObj implements ApplicationDto {

    @Test
    void shouldConstructAndReturnGetters() {
        TagCategoryAppDto dto = new TagCategoryAppDto("cat-1", "心内科", null, 1, "心血管内科",
                "admin", "admin", LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 1, 2, 0, 0), false);
        TestIo.input("id", "cat-1");
        TestIo.output("name", dto.getName());
        assertEquals("cat-1", dto.getId());
        assertEquals("心内科", dto.getName());
        assertNull(dto.getParentId());
        assertEquals(1, dto.getSort());
        assertEquals("心血管内科", dto.getDescription());
        assertEquals("admin", dto.getCreatedBy());
        assertEquals("admin", dto.getUpdatedBy());
        assertEquals(LocalDateTime.of(2026, 1, 1, 0, 0), dto.getCreatedAt());
        assertEquals(LocalDateTime.of(2026, 1, 2, 0, 0), dto.getUpdatedAt());
        assertFalse(dto.isBuiltIn());
    }

}
