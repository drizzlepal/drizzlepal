package com.drizzlepal.domains.auth.infrastructure.controller.response;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RolePageInfraResultTest {

    @Test
    void constructor_shouldExposeAllFields() {
        List<RoleInfraResult> records = List.of();

        TestIo.input("page", 2);
        RolePageInfraResult result = new RolePageInfraResult(records, 42L, 2, 20);
        TestIo.output("total", result.getTotal());

        assertEquals(records, result.getRecords());
        assertEquals(42L, result.getTotal());
        assertEquals(2, result.getPage());
        assertEquals(20, result.getSize());
    }

}
