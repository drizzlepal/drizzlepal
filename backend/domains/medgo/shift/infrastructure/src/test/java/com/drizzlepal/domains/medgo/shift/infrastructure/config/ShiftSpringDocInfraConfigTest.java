package com.drizzlepal.domains.medgo.shift.infrastructure.config;

import org.junit.jupiter.api.Test;
import org.springdoc.core.models.GroupedOpenApi;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ShiftSpringDocInfraConfigTest {

    @Test
    void shiftGroupedOpenApi_shouldBuildGroupedOpenApi() {
        ShiftSpringDocInfraConfig config = new ShiftSpringDocInfraConfig();

        TestIo.input("group", "medgo-shift");
        GroupedOpenApi groupedOpenApi = config.shiftGroupedOpenApi();
        TestIo.output("group", groupedOpenApi.getGroup());

        assertNotNull(groupedOpenApi);
        assertEquals("medgo-shift", groupedOpenApi.getGroup());
    }
}
