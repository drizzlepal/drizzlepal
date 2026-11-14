package com.drizzlepal.domains.auth.application.dto;

import java.util.List;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class CreateOrganizationAppDtoTestDomainValueObj implements ApplicationDto {

    @Test
    void shouldConstructAndReturnGetters() {
        CreateOrganizationAppDto dto = new CreateOrganizationAppDto("org-1", "总部", null, 1, "描述",
                List.of("tag-1"));
        TestIo.input("id", "org-1");
        TestIo.output("name", dto.getName());
        assertEquals("org-1", dto.getId());
        assertEquals("总部", dto.getName());
        assertNull(dto.getParentId());
        assertEquals(1, dto.getSort());
        assertEquals("描述", dto.getDescription());
        assertEquals(List.of("tag-1"), dto.getTagIds());
    }

}
