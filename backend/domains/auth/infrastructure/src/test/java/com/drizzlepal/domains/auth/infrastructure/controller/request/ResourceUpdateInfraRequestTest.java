package com.drizzlepal.domains.auth.infrastructure.controller.request;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ResourceUpdateInfraRequestTest {

    @Test
    void gettersAndSetters_shouldRoundTripAllFields() {
        ResourceUpdateInfraRequest request = new ResourceUpdateInfraRequest();
        request.setType("MENU");
        request.setName("新资源名");
        request.setTagId("tag-2");

        TestIo.input("type", request.getType());

        assertEquals("MENU", request.getType());
        assertEquals("新资源名", request.getName());
        assertEquals("tag-2", request.getTagId());
    }

    @Test
    void defaults_shouldBeNull() {
        ResourceUpdateInfraRequest request = new ResourceUpdateInfraRequest();

        TestIo.input("type", request.getType());

        assertNull(request.getType());
        assertNull(request.getName());
        assertNull(request.getTagId());
    }

}
