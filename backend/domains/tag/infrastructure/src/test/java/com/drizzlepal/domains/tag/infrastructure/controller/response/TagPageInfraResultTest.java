package com.drizzlepal.domains.tag.infrastructure.controller.response;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TagPageInfraResultTest {

    @Test
    void constructor_shouldExposeAllFields() {
        List<TagInfraResult> records = List.of();

        TestIo.input("page", 2);
        TagPageInfraResult result = new TagPageInfraResult(records, 42L, 2, 20);
        TestIo.output("total", result.getTotal());

        assertEquals(records, result.getRecords());
        assertEquals(42L, result.getTotal());
        assertEquals(2, result.getPage());
        assertEquals(20, result.getSize());
    }

}
