package com.drizzlepal.domains.auth.application.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.auth.domain.model.enums.OrganizationStatusDomainEnum;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class OrganizationNodeAppDtoDomainValueObjTest implements ApplicationDto {

    @Test
    void shouldConstructAndReturnGetters() {
        LocalDateTime now = LocalDateTime.of(2026, 1, 1, 0, 0);
        OrganizationNodeAppDto dto = new OrganizationNodeAppDto("org-1", "总部", null, 1,
                OrganizationStatusDomainEnum.ACTIVE, "描述", List.of("tag-1"), now, now, "admin", "admin", List.of());
        TestIo.input("id", "org-1");
        TestIo.output("name", dto.getName());
        assertEquals("org-1", dto.getId());
        assertEquals("总部", dto.getName());
        assertNull(dto.getParentId());
        assertEquals(1, dto.getSort());
        assertEquals(OrganizationStatusDomainEnum.ACTIVE, dto.getStatus());
        assertEquals("描述", dto.getDescription());
        assertEquals(List.of("tag-1"), dto.getTagIds());
        assertEquals(now, dto.getCreatedAt());
        assertEquals(now, dto.getUpdatedAt());
        assertEquals("admin", dto.getCreatedBy());
        assertEquals("admin", dto.getUpdatedBy());
        assertEquals(0, dto.getChildren().size());
    }

}
