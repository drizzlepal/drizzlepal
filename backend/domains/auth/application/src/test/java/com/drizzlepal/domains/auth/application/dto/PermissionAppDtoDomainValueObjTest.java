package com.drizzlepal.domains.auth.application.dto;

import java.time.LocalDateTime;
import java.util.Set;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class PermissionAppDtoDomainValueObjTest implements ApplicationDto {

    @Test
    void shouldConstructAndReturnGetters() {
        LocalDateTime now = LocalDateTime.of(2026, 1, 1, 0, 0);
        PermissionAppDto dto = new PermissionAppDto("perm-1", "用户管理", Set.of("res-1"), now, now, "admin",
                "admin", true);
        TestIo.input("id", "perm-1");
        TestIo.output("name", dto.getName());
        assertEquals("perm-1", dto.getId());
        assertEquals("用户管理", dto.getName());
        assertEquals(Set.of("res-1"), dto.getResourceIds());
        assertEquals(now, dto.getCreatedAt());
        assertEquals(now, dto.getUpdatedAt());
        assertEquals("admin", dto.getCreatedBy());
        assertEquals("admin", dto.getUpdatedBy());
        assertTrue(dto.isBuiltIn());
    }

}
