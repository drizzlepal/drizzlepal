package com.drizzlepal.domains.tag.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class CreateTagCategoryAppDtoDomainValueObjTest implements ApplicationDto {

    @Test
    void shouldConstructAndReturnGetters() {
        CreateTagCategoryAppDto dto = new CreateTagCategoryAppDto("心内科", null, 1, "心血管内科");
        TestIo.input("name", "心内科");
        TestIo.output("sort", dto.getSort());
        assertEquals("心内科", dto.getName());
        assertNull(dto.getParentId());
        assertEquals(1, dto.getSort());
        assertEquals("心血管内科", dto.getDescription());
    }

}
