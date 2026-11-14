package com.drizzlepal.domains.auth.application.dto;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ResourceAppDtoTestDomainValueObj implements ApplicationDto {

    @Test
    void shouldConstructAndReturnGetters() {
        LocalDateTime now = LocalDateTime.of(2026, 1, 1, 0, 0);
        ResourceAppDto dto = new ResourceAppDto("res-1", "API", "查询用户", now, now, "admin", "admin", false,
                "tag-1");
        TestIo.input("id", "res-1");
        TestIo.output("name", dto.getName());
        assertEquals("res-1", dto.getId());
        assertEquals("API", dto.getType());
        assertEquals("查询用户", dto.getName());
        assertEquals(now, dto.getCreatedAt());
        assertEquals(now, dto.getUpdatedAt());
        assertEquals("admin", dto.getCreatedBy());
        assertEquals("admin", dto.getUpdatedBy());
        assertFalse(dto.isBuiltIn());
        assertEquals("tag-1", dto.getTagId());
    }

}
