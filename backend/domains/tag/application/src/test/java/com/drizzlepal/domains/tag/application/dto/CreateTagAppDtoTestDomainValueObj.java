package com.drizzlepal.domains.tag.application.dto;

import java.util.List;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class CreateTagAppDtoTestDomainValueObj implements ApplicationDto {

    @Test
    void shouldConstructAndReturnGetters() {
        CreateTagAppDto dto = new CreateTagAppDto("标签一", "tag-1", List.of("cat-1"), "#FF0000", "描述",
                null);
        TestIo.input("name", "标签一");
        TestIo.output("slug", dto.getSlug());
        assertEquals("标签一", dto.getName());
        assertEquals("tag-1", dto.getSlug());
        assertEquals("#FF0000", dto.getColor());
        assertEquals("描述", dto.getDescription());
        assertEquals(List.of("cat-1"), dto.getCategoryIds());
        assertNull(dto.getAliases());
    }

}
