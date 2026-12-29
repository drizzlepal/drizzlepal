package com.drizzlepal.domains.auth.infrastructure.controller.request;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ResourceCreateInfraRequestTest {

    @Test
    void gettersAndSetters_shouldRoundTripAllFields() {
        ResourceCreateInfraRequest request = new ResourceCreateInfraRequest();
        request.setId("res-1");
        request.setType("API");
        request.setName("用户 API");
        request.setTagId("tag-1");

        TestIo.input("id", request.getId());
        TestIo.output("type", request.getType());

        assertEquals("res-1", request.getId());
        assertEquals("API", request.getType());
        assertEquals("用户 API", request.getName());
        assertEquals("tag-1", request.getTagId());
    }

    @Test
    void defaults_shouldBeNull() {
        ResourceCreateInfraRequest request = new ResourceCreateInfraRequest();

        TestIo.input("id", request.getId());

        assertNull(request.getId());
        assertNull(request.getType());
        assertNull(request.getName());
        assertNull(request.getTagId());
    }

}
