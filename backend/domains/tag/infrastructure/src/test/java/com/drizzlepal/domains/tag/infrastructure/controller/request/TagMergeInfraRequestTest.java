package com.drizzlepal.domains.tag.infrastructure.controller.request;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class TagMergeInfraRequestTest {

    @Test
    void gettersAndSetters_shouldRoundTripSourceAndTarget() {
        TagMergeInfraRequest request = new TagMergeInfraRequest();
        request.setSourceId("source-tag");
        request.setTargetId("target-tag");

        TestIo.input("sourceId", request.getSourceId());
        TestIo.input("targetId", request.getTargetId());

        assertEquals("source-tag", request.getSourceId());
        assertEquals("target-tag", request.getTargetId());

        TestIo.output("sourceAndTargetSet", true);
    }

    @Test
    void defaults_shouldBeNullForSourceAndTarget() {
        TagMergeInfraRequest request = new TagMergeInfraRequest();

        TestIo.input("sourceId", request.getSourceId());
        TestIo.input("targetId", request.getTargetId());

        assertNull(request.getSourceId());
        assertNull(request.getTargetId());

        TestIo.output("defaultsNull", true);
    }
}
