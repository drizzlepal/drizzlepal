package com.drizzlepal.domains.medgo.staffing.infrastructure.config;

import com.drizzlepal.commons.test.TestIo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StaffingMybatisPlusInfraConfigTest {

    @Test
    void shouldInstantiate() {
        TestIo.input("clazz", StaffingMybatisPlusInfraConfig.class.getName());
        StaffingMybatisPlusInfraConfig config = new StaffingMybatisPlusInfraConfig();
        TestIo.output("config", config);
        assertNotNull(config);
    }

}
