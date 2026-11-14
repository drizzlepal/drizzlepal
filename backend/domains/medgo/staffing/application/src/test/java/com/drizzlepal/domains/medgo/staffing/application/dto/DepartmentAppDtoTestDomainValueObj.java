package com.drizzlepal.domains.medgo.staffing.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DepartmentAppDtoTestDomainValueObj implements ApplicationDto {

    @Test
    void shouldConstructAndReturnGetters() {
        DepartmentAppDto dto = new DepartmentAppDto("dept-1", "心内科", "心内", "心血管内科", 1);
        TestIo.input("id", "dept-1");
        TestIo.output("name", dto.getName());
        assertEquals("dept-1", dto.getId());
        assertEquals("心内科", dto.getName());
        assertEquals("心内", dto.getAlias());
        assertEquals("心血管内科", dto.getDescription());
        assertEquals(1, dto.getSort());
    }

}
