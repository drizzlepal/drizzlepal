package com.drizzlepal.domains.tag.application.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class TagAppDtoTestDomainValueObj implements ApplicationDto {

    @Test
    void shouldConstructAndReturnGetters() {
        TagAppDto dto = new TagAppDto("tag-1", "标签一", "tag-1", List.of("cat-1"), "#FF0000", "描述",
                List.of("别名"), 5, "admin", "admin",
                LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 1, 2, 0, 0), false);
        TestIo.input("id", "tag-1");
        TestIo.output("name", dto.getName());
        assertEquals("tag-1", dto.getId());
        assertEquals("标签一", dto.getName());
        assertEquals("tag-1", dto.getSlug());
        assertEquals(List.of("cat-1"), dto.getCategoryIds());
        assertEquals("#FF0000", dto.getColor());
        assertEquals("描述", dto.getDescription());
        assertEquals(List.of("别名"), dto.getAliases());
        assertEquals(5, dto.getUsageCount());
        assertEquals("admin", dto.getCreatedBy());
        assertEquals("admin", dto.getUpdatedBy());
        assertEquals(LocalDateTime.of(2026, 1, 1, 0, 0), dto.getCreatedAt());
        assertEquals(LocalDateTime.of(2026, 1, 2, 0, 0), dto.getUpdatedAt());
        assertFalse(dto.isBuiltIn());
    }

}
