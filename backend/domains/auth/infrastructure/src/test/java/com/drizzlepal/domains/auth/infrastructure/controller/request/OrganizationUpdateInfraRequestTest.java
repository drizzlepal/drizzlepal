package com.drizzlepal.domains.auth.infrastructure.controller.request;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class OrganizationUpdateInfraRequestTest {

    @Test
    void gettersAndSetters_shouldRoundTripAllFields() {
        OrganizationUpdateInfraRequest request = new OrganizationUpdateInfraRequest();
        request.setName("新名称");
        request.setParentId("org-root");
        request.setSort(3);
        request.setDescription("新描述");

        TestIo.input("name", request.getName());
        TestIo.output("sort", request.getSort());

        assertEquals("新名称", request.getName());
        assertEquals("org-root", request.getParentId());
        assertEquals(Integer.valueOf(3), request.getSort());
        assertEquals("新描述", request.getDescription());
    }

    @Test
    void defaults_shouldBeNullForOptionalFields() {
        OrganizationUpdateInfraRequest request = new OrganizationUpdateInfraRequest();

        TestIo.input("name", request.getName());

        assertNull(request.getName());
        assertNull(request.getParentId());
        assertNull(request.getSort());
        assertNull(request.getDescription());
    }

}
