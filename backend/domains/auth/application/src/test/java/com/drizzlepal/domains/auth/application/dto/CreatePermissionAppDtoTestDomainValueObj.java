package com.drizzlepal.domains.auth.application.dto;

import java.util.Set;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class CreatePermissionAppDtoTestDomainValueObj implements ApplicationDto {

    @Test
    void shouldConstructAndReturnGetters() {
        CreatePermissionAppDto dto = new CreatePermissionAppDto("perm-1", "用户管理", Set.of("res-1"));
        TestIo.input("id", "perm-1");
        TestIo.output("name", dto.getName());
        assertEquals("perm-1", dto.getId());
        assertEquals("用户管理", dto.getName());
        assertEquals(Set.of("res-1"), dto.getResourceIds());
    }

}
