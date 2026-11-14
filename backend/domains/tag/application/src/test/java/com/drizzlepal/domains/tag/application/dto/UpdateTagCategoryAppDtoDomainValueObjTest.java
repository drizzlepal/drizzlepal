package com.drizzlepal.domains.tag.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class UpdateTagCategoryAppDtoDomainValueObjTest implements ApplicationDto {

    @Test
    void shouldConstructAndReturnGetters() {
        UpdateTagCategoryAppDto dto = new UpdateTagCategoryAppDto("cat-1", "心内科二", null, 5, "新简介");
        TestIo.input("id", "cat-1");
        TestIo.output("name", dto.getName());
        assertEquals("cat-1", dto.getId());
        assertEquals("心内科二", dto.getName());
        assertNull(dto.getParentId());
        assertEquals(5, dto.getSort());
        assertEquals("新简介", dto.getDescription());
    }

}
