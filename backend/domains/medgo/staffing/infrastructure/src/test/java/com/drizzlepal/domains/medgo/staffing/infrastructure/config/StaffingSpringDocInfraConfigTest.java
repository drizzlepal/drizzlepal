package com.drizzlepal.domains.medgo.staffing.infrastructure.config;

import com.drizzlepal.commons.test.TestIo;
import org.springdoc.core.models.GroupedOpenApi;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StaffingSpringDocInfraConfigTest {

    @Test
    void shouldStaffingGroupedOpenApi() {
        StaffingSpringDocInfraConfig config = new StaffingSpringDocInfraConfig();
        TestIo.input("config", config);
        GroupedOpenApi groupedOpenApi = config.staffingGroupedOpenApi();
        TestIo.output("group", groupedOpenApi);
        assertNotNull(groupedOpenApi);
        assertEquals("medgo-staffing", groupedOpenApi.getGroup());
    }

}
