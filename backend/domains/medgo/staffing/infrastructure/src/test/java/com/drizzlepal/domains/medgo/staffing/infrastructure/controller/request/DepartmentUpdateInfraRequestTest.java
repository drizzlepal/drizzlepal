package com.drizzlepal.domains.medgo.staffing.infrastructure.controller.request;

import com.drizzlepal.commons.test.TestIo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DepartmentUpdateInfraRequestTest {

    @Test
    void shouldSetAndGetAllFields() {
        DepartmentUpdateInfraRequest request = new DepartmentUpdateInfraRequest();
        TestIo.input("name", "心内科");
        TestIo.input("alias", "心内");
        TestIo.input("description", "心血管内科");
        TestIo.input("sort", 3);
        request.setName("心内科");
        request.setAlias("心内");
        request.setDescription("心血管内科");
        request.setSort(3);
        TestIo.output("name", request.getName());
        assertEquals("心内科", request.getName());
        assertEquals("心内", request.getAlias());
        assertEquals("心血管内科", request.getDescription());
        assertEquals(3, request.getSort());
    }

}
