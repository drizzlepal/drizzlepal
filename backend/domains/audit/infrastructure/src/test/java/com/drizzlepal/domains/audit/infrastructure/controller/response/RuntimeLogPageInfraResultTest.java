package com.drizzlepal.domains.audit.infrastructure.controller.response;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RuntimeLogPageInfraResultTest {

    @Test
    void constructor_shouldExposeAllFields() {
        List<RuntimeLogInfraResult> records = List.of();

        TestIo.input("page", 3);
        RuntimeLogPageInfraResult result = new RuntimeLogPageInfraResult(records, 100L, 3, 10);
        TestIo.output("total", result.getTotal());

        assertEquals(records, result.getRecords());
        assertEquals(100L, result.getTotal());
        assertEquals(3, result.getPage());
        assertEquals(10, result.getSize());
    }

}
