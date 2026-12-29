package com.drizzlepal.domains.auth.infrastructure.controller.response;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UserPageInfraResultTest {

    @Test
    void constructor_shouldExposeAllFields() {
        List<UserInfraResult> records = List.of();

        TestIo.input("page", 1);
        UserPageInfraResult result = new UserPageInfraResult(records, 10L, 1, 20);
        TestIo.output("total", result.getTotal());

        assertEquals(records, result.getRecords());
        assertEquals(10L, result.getTotal());
        assertEquals(1, result.getPage());
        assertEquals(20, result.getSize());
    }

}
