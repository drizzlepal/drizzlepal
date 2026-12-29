package com.drizzlepal.domains.auth.infrastructure.controller.response;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ResourcePageInfraResultTest {

    @Test
    void constructor_shouldExposeAllFields() {
        List<ResourceInfraResult> records = List.of();

        TestIo.input("page", 3);
        ResourcePageInfraResult result = new ResourcePageInfraResult(records, 100L, 3, 10);
        TestIo.output("total", result.getTotal());

        assertEquals(records, result.getRecords());
        assertEquals(100L, result.getTotal());
        assertEquals(3, result.getPage());
        assertEquals(10, result.getSize());
    }

}
