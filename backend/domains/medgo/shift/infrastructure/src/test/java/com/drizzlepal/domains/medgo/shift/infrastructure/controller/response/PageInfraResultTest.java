package com.drizzlepal.domains.medgo.shift.infrastructure.controller.response;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class PageInfraResultTest {

    @Test
    void getters_shouldReturnAllFields() {
        PageInfraResult<String> result = new PageInfraResult<>(List.of("a", "b"), 42L, 2, 20);

        TestIo.input("records", result.getRecords());
        TestIo.output("records", result.getRecords());
        TestIo.output("total", result.getTotal());
        TestIo.output("page", result.getPage());
        TestIo.output("size", result.getSize());

        assertEquals(List.of("a", "b"), result.getRecords());
        assertEquals(42L, result.getTotal());
        assertEquals(2, result.getPage());
        assertEquals(20, result.getSize());
    }

    @Test
    void getters_shouldReturnDefaultsWhenEmpty() {
        PageInfraResult<String> result = new PageInfraResult<>(List.of(), 0L, 1, 10);

        TestIo.input("total", 0L);
        TestIo.output("total", result.getTotal());
        TestIo.output("page", result.getPage());

        assertTrue(result.getRecords().isEmpty());
        assertEquals(0L, result.getTotal());
        assertEquals(1, result.getPage());
        assertEquals(10, result.getSize());
    }
}
