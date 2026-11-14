package com.drizzlepal.domains.tag.infrastructure.controller.request;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class TagCategoryUpdateInfraRequestTest {

    @Test
    void gettersAndSetters_shouldRoundTripAllFields() {
        TagCategoryUpdateInfraRequest request = new TagCategoryUpdateInfraRequest();
        request.setName("updated-category");
        request.setParentId("parent-1");
        request.setSort(5);
        request.setDescription("updated description");

        TestIo.input("name", request.getName());
        TestIo.input("parentId", request.getParentId());
        TestIo.input("sort", request.getSort());
        TestIo.input("description", request.getDescription());

        assertEquals("updated-category", request.getName());
        assertEquals("parent-1", request.getParentId());
        assertEquals(5, request.getSort());
        assertEquals("updated description", request.getDescription());

        TestIo.output("allFieldsSet", true);
    }

    @Test
    void defaults_shouldBeNullForParentAndDescriptionZeroSort() {
        TagCategoryUpdateInfraRequest request = new TagCategoryUpdateInfraRequest();

        TestIo.input("name", request.getName());
        TestIo.input("parentId", request.getParentId());
        TestIo.input("sort", request.getSort());
        TestIo.input("description", request.getDescription());

        assertNull(request.getName());
        assertNull(request.getParentId());
        assertEquals(0, request.getSort());
        assertNull(request.getDescription());

        TestIo.output("defaultsNull", true);
    }
}
