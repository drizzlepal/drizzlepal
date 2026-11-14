package com.drizzlepal.domains.medgo.staffing.infrastructure.controller.response;

import com.drizzlepal.commons.test.TestIo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DepartmentInfraResultTest {

    @Test
    void shouldConstructAndGet() {
        DepartmentInfraResult result = new DepartmentInfraResult("dept-1", "心内科", "心内", "心血管内科", 3);
        TestIo.input("id", "dept-1");
        TestIo.input("name", "心内科");
        TestIo.input("sort", 3);
        assertEquals("dept-1", result.getId());
        TestIo.output("name", result.getName());
        assertEquals("心内科", result.getName());
        assertEquals("心内", result.getAlias());
        assertEquals("心血管内科", result.getDescription());
        assertEquals(3, result.getSort());
    }

}
