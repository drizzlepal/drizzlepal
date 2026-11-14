package com.drizzlepal.domains.auth.application.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DataPermissionPolicyAppDtoDomainValueObjTest implements ApplicationDto {

    @Test
    void shouldConstructAndReturnGetters() {
        LocalDateTime now = LocalDateTime.of(2026, 1, 1, 0, 0);
        DataPermissionPolicyAppDto dto = new DataPermissionPolicyAppDto("policy-1", "role-1", "res-1", "ALL",
                List.of("v1", "v2"), now, now, "admin", "admin");
        TestIo.input("id", "policy-1");
        TestIo.output("scopeType", dto.getScopeType());
        assertEquals("policy-1", dto.getId());
        assertEquals("role-1", dto.getRoleId());
        assertEquals("res-1", dto.getResourceId());
        assertEquals("ALL", dto.getScopeType());
        assertEquals(List.of("v1", "v2"), dto.getScopeValues());
        assertEquals(now, dto.getCreatedAt());
        assertEquals(now, dto.getUpdatedAt());
        assertEquals("admin", dto.getCreatedBy());
        assertEquals("admin", dto.getUpdatedBy());
    }

}
