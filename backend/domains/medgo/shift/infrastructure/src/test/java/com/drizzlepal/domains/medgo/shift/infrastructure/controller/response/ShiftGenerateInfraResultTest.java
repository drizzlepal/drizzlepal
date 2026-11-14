package com.drizzlepal.domains.medgo.shift.infrastructure.controller.response;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ShiftGenerateInfraResultTest {

    @Test
    void getCreated_shouldReturnCreatedCount() {
        ShiftGenerateInfraResult result = new ShiftGenerateInfraResult(7);

        TestIo.input("created", 7);
        TestIo.output("created", result.getCreated());

        assertEquals(7, result.getCreated());
    }

    @Test
    void getCreated_shouldReturnZeroWhenNoneCreated() {
        ShiftGenerateInfraResult result = new ShiftGenerateInfraResult(0);

        TestIo.input("created", 0);
        TestIo.output("created", result.getCreated());

        assertEquals(0, result.getCreated());
    }
}
