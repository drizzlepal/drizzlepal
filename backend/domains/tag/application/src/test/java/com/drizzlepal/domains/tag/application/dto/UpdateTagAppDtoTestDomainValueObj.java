package com.drizzlepal.domains.tag.application.dto;

import java.util.List;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class UpdateTagAppDtoTestDomainValueObj implements ApplicationDto {

    @Test
    void shouldConstructAndReturnGetters() {
        UpdateTagAppDto dto = new UpdateTagAppDto("tag-1", "标签二", "tag-2", List.of("cat-1"), "#00FF00", "新描述",
                null);
        TestIo.input("id", "tag-1");
        TestIo.output("name", dto.getName());
        assertEquals("tag-1", dto.getId());
        assertEquals("标签二", dto.getName());
        assertEquals("tag-2", dto.getSlug());
        assertEquals("#00FF00", dto.getColor());
        assertEquals("新描述", dto.getDescription());
        assertEquals(List.of("cat-1"), dto.getCategoryIds());
        assertNull(dto.getAliases());
    }

}
