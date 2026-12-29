package com.drizzlepal.domains.audit.infrastructure.controller.response;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OperationLogPageInfraResultTest {

    @Test
    void constructor_shouldExposeAllFields() {
        List<OperationLogInfraResult> records = List.of();

        TestIo.input("page", 1);
        OperationLogPageInfraResult result = new OperationLogPageInfraResult(records, 7L, 1, 20);
        TestIo.output("total", result.getTotal());

        assertEquals(records, result.getRecords());
        assertEquals(7L, result.getTotal());
        assertEquals(1, result.getPage());
        assertEquals(20, result.getSize());
    }

}
