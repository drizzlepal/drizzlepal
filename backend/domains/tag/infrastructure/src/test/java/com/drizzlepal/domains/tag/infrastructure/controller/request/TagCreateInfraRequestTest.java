package com.drizzlepal.domains.tag.infrastructure.controller.request;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TagCreateInfraRequestTest {

    @Test
    void gettersAndSetters_shouldRoundTripAllFields() {
        TagCreateInfraRequest request = new TagCreateInfraRequest();
        request.setName("Java");
        request.setSlug("java");
        request.setCategoryIds(List.of("cat-1"));
        request.setColor("#fff000");
        request.setDescription("描述");
        request.setAliases(List.of("alias-a"));

        TestIo.input("name", request.getName());
        TestIo.output("name", request.getName());
        TestIo.output("categoryIds", request.getCategoryIds());

        assertEquals("Java", request.getName());
        assertEquals("java", request.getSlug());
        assertEquals(List.of("cat-1"), request.getCategoryIds());
        assertEquals("#fff000", request.getColor());
        assertEquals("描述", request.getDescription());
        assertEquals(List.of("alias-a"), request.getAliases());
    }

    @Test
    void defaults_shouldBeNullForOptionalFields() {
        TagCreateInfraRequest request = new TagCreateInfraRequest();

        TestIo.input("name", request.getName());

        assertNull(request.getName());
        assertNull(request.getSlug());
        assertNull(request.getCategoryIds());
        assertNull(request.getColor());
        assertNull(request.getDescription());
        assertNull(request.getAliases());
    }

}
