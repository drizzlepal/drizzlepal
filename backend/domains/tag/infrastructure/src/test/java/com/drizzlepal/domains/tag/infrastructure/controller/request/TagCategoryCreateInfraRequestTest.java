package com.drizzlepal.domains.tag.infrastructure.controller.request;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TagCategoryCreateInfraRequestTest {

    @Test
    void gettersAndSetters_shouldRoundTripAllFields() {
        TagCategoryCreateInfraRequest request = new TagCategoryCreateInfraRequest();
        request.setName("后端");
        request.setParentId("cat-root");
        request.setSort(3);
        request.setDescription("后端类别");

        TestIo.input("name", request.getName());
        TestIo.output("sort", request.getSort());

        assertEquals("后端", request.getName());
        assertEquals("cat-root", request.getParentId());
        assertEquals(3, request.getSort());
        assertEquals("后端类别", request.getDescription());
    }

    @Test
    void defaults_shouldBeNullForOptionalFields() {
        TagCategoryCreateInfraRequest request = new TagCategoryCreateInfraRequest();

        TestIo.input("name", request.getName());

        assertNull(request.getName());
        assertNull(request.getParentId());
        assertEquals(0, request.getSort());
        assertNull(request.getDescription());
    }

}
