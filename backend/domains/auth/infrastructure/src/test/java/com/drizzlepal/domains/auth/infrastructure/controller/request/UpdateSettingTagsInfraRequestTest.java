package com.drizzlepal.domains.auth.infrastructure.controller.request;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class UpdateSettingTagsInfraRequestTest {

    @Test
    void constructor_shouldRoundTripAllFields() {
        UpdateSettingTagsInfraRequest request = new UpdateSettingTagsInfraRequest(List.of("tag-1", "tag-2"));

        TestIo.input("tagIds", request.getTagIds());

        assertEquals(List.of("tag-1", "tag-2"), request.getTagIds());
    }

    @Test
    void setters_shouldRoundTrip() {
        TestIo.input("call", "setters");
        UpdateSettingTagsInfraRequest request = new UpdateSettingTagsInfraRequest(List.of("tag-1"));
        request.setTagIds(List.of("tag-2", "tag-3"));
        TestIo.output("newTagIds", request.getTagIds());

        assertEquals(List.of("tag-2", "tag-3"), request.getTagIds());
    }

}
