package com.drizzlepal.domains.auth.application.dto;

import java.time.LocalDateTime;
import java.util.Set;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RoleAppDtoDomainValueObjTest implements ApplicationDto {

    @Test
    void shouldConstructAndReturnGetters() {
        LocalDateTime now = LocalDateTime.of(2026, 1, 1, 0, 0);
        RoleAppDto dto = new RoleAppDto("role-1", "管理员", "ACTIVE", Set.of("perm-1"), now, now, "admin", "admin",
                true);
        TestIo.input("id", "role-1");
        TestIo.output("name", dto.getName());
        assertEquals("role-1", dto.getId());
        assertEquals("管理员", dto.getName());
        assertEquals("ACTIVE", dto.getStatus());
        assertEquals(Set.of("perm-1"), dto.getPermissionIds());
        assertEquals(now, dto.getCreatedAt());
        assertEquals(now, dto.getUpdatedAt());
        assertEquals("admin", dto.getCreatedBy());
        assertEquals("admin", dto.getUpdatedBy());
        assertTrue(dto.isBuiltIn());
    }

}
