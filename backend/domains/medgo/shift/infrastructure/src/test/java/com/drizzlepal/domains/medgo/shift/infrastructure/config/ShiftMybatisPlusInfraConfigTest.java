package com.drizzlepal.domains.medgo.shift.infrastructure.config;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ShiftMybatisPlusInfraConfigTest {

    @Test
    void config_shouldBeInstantiable() {
        TestIo.input("bean", "ShiftMybatisPlusInfraConfig");
        ShiftMybatisPlusInfraConfig config = new ShiftMybatisPlusInfraConfig();
        TestIo.output("notNull", Boolean.toString(config != null));

        assertNotNull(config);
    }
}
