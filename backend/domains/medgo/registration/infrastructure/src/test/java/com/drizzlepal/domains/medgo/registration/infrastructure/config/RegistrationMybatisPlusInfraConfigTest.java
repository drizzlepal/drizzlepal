package com.drizzlepal.domains.medgo.registration.infrastructure.config;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RegistrationMybatisPlusInfraConfigTest {

    @Test
    void configBeanInstance() {
        RegistrationMybatisPlusInfraConfig config = new RegistrationMybatisPlusInfraConfig();
        TestIo.input("class", "RegistrationMybatisPlusInfraConfig");
        TestIo.output("instance", config);
        assertNotNull(config);
        assertTrue(config instanceof com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig);
    }

}
