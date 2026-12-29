package com.drizzlepal.domains.auth.infrastructure.controller.response;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OrganizationPageInfraResultTest {

    @Test
    void constructor_shouldExposeAllFields() {
        List<OrganizationInfraResult> records = List.of();

        TestIo.input("page", 1);
        OrganizationPageInfraResult result = new OrganizationPageInfraResult(records, 5L, 1, 10);
        TestIo.output("total", result.getTotal());

        assertEquals(records, result.getRecords());
        assertEquals(5L, result.getTotal());
        assertEquals(1, result.getPage());
        assertEquals(10, result.getSize());
    }

}
