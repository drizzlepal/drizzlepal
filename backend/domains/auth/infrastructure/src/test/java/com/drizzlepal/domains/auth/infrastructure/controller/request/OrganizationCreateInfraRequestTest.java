package com.drizzlepal.domains.auth.infrastructure.controller.request;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class OrganizationCreateInfraRequestTest {

    @Test
    void gettersAndSetters_shouldRoundTripAllFields() {
        OrganizationCreateInfraRequest request = new OrganizationCreateInfraRequest();
        request.setId("org-1");
        request.setName("组织名");
        request.setParentId(null);
        request.setSort(2);
        request.setDescription("描述");
        request.setTagIds(List.of("tag-1"));

        TestIo.input("id", request.getId());
        TestIo.output("sort", request.getSort());

        assertEquals("org-1", request.getId());
        assertEquals("组织名", request.getName());
        assertEquals(null, request.getParentId());
        assertEquals(Integer.valueOf(2), request.getSort());
        assertEquals("描述", request.getDescription());
        assertEquals(List.of("tag-1"), request.getTagIds());
    }

    @Test
    void defaults_shouldBeNullForOptionalFields() {
        OrganizationCreateInfraRequest request = new OrganizationCreateInfraRequest();

        TestIo.input("id", request.getId());

        assertNull(request.getId());
        assertNull(request.getName());
        assertNull(request.getParentId());
        assertNull(request.getSort());
        assertNull(request.getDescription());
        assertNull(request.getTagIds());
    }

}
