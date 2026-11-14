package com.drizzlepal.domains.tag.infrastructure.controller.request;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class TagUpdateInfraRequestTest {

    @Test
    void gettersAndSetters_shouldRoundTripAllFields() {
        TagUpdateInfraRequest request = new TagUpdateInfraRequest();
        request.setName("updated-tag");
        request.setSlug("updated-slug");
        request.setCategoryIds(List.of("cat-1", "cat-2"));
        request.setColor("#00ff00");
        request.setDescription("updated description");
        request.setAliases(List.of("alias-a", "alias-b"));

        TestIo.input("name", request.getName());
        TestIo.input("slug", request.getSlug());
        TestIo.input("categoryIds", request.getCategoryIds());
        TestIo.input("color", request.getColor());
        TestIo.input("description", request.getDescription());
        TestIo.input("aliases", request.getAliases());

        assertEquals("updated-tag", request.getName());
        assertEquals("updated-slug", request.getSlug());
        assertEquals(List.of("cat-1", "cat-2"), request.getCategoryIds());
        assertEquals("#00ff00", request.getColor());
        assertEquals("updated description", request.getDescription());
        assertEquals(List.of("alias-a", "alias-b"), request.getAliases());

        TestIo.output("allFieldsSet", true);
    }

    @Test
    void defaults_shouldBeNullForOptionalFields() {
        TagUpdateInfraRequest request = new TagUpdateInfraRequest();

        TestIo.input("name", request.getName());
        TestIo.input("slug", request.getSlug());
        TestIo.input("categoryIds", request.getCategoryIds());
        TestIo.input("color", request.getColor());
        TestIo.input("description", request.getDescription());
        TestIo.input("aliases", request.getAliases());

        assertNull(request.getName());
        assertNull(request.getSlug());
        assertNull(request.getCategoryIds());
        assertNull(request.getColor());
        assertNull(request.getDescription());
        assertNull(request.getAliases());

        TestIo.output("defaultsNull", true);
    }
}
