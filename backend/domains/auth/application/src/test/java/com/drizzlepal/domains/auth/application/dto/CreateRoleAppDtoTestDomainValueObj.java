package com.drizzlepal.domains.auth.application.dto;

import java.util.Set;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class CreateRoleAppDtoTestDomainValueObj implements ApplicationDto {

    @Test
    void shouldConstructAndReturnGetters() {
        CreateRoleAppDto dto = new CreateRoleAppDto("role-1", "管理员", Set.of("perm-1"));
        TestIo.input("id", "role-1");
        TestIo.output("name", dto.getName());
        assertEquals("role-1", dto.getId());
        assertEquals("管理员", dto.getName());
        assertEquals(Set.of("perm-1"), dto.getPermissionIds());
    }

}
