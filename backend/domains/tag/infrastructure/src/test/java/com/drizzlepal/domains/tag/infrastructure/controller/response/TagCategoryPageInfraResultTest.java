package com.drizzlepal.domains.tag.infrastructure.controller.response;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class TagCategoryPageInfraResultTest {

    @Test
    void constructorAndGetters_shouldReturnAllValues() {
        TagCategoryInfraResult record = new TagCategoryInfraResult("c1", "Backend", null, 1, "desc",
                "admin", "admin", LocalDateTime.of(2026, 8, 12, 10, 0), LocalDateTime.of(2026, 8, 12, 11, 0), false);
        List<TagCategoryInfraResult> records = List.of(record);
        TagCategoryPageInfraResult result = new TagCategoryPageInfraResult(records, 42L, 2, 10);

        TestIo.input("recordsSize", records.size());
        TestIo.input("total", result.getTotal());
        TestIo.input("page", result.getPage());
        TestIo.input("size", result.getSize());

        assertEquals(records, result.getRecords());
        assertEquals(42L, result.getTotal());
        assertEquals(2, result.getPage());
        assertEquals(10, result.getSize());

        TestIo.output("allFieldsSet", true);
    }

    @Test
    void emptyRecords_shouldReturnEmptyList() {
        TagCategoryPageInfraResult result = new TagCategoryPageInfraResult(List.of(), 0L, 1, 20);

        TestIo.input("recordsSize", result.getRecords().size());
        TestIo.input("total", result.getTotal());

        assertTrue(result.getRecords().isEmpty());
        assertEquals(0L, result.getTotal());
        assertEquals(1, result.getPage());
        assertEquals(20, result.getSize());

        TestIo.output("emptyRecords", true);
    }
}
