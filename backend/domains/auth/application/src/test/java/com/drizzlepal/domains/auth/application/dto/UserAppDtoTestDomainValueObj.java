package com.drizzlepal.domains.auth.application.dto;

import java.time.LocalDateTime;
import java.util.Set;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class UserAppDtoTestDomainValueObj implements ApplicationDto {

    @Test
    void shouldConstructAndReturnGetters() {
        LocalDateTime now = LocalDateTime.of(2026, 1, 1, 0, 0);
        UserAppDto dto = new UserAppDto("user-1", "alice", "a@b.com", "13800000000", "ACTIVE", Set.of("role-1"),
                now, now, "admin", "admin", true);
        TestIo.input("id", "user-1");
        TestIo.output("username", dto.getUsername());
        assertEquals("user-1", dto.getId());
        assertEquals("alice", dto.getUsername());
        assertEquals("a@b.com", dto.getEmail());
        assertEquals("13800000000", dto.getMobile());
        assertEquals("ACTIVE", dto.getStatus());
        assertEquals(Set.of("role-1"), dto.getRoleIds());
        assertEquals(now, dto.getCreatedAt());
        assertEquals(now, dto.getUpdatedAt());
        assertEquals("admin", dto.getCreatedBy());
        assertEquals("admin", dto.getUpdatedBy());
        assertTrue(dto.isBuiltIn());
    }

}
