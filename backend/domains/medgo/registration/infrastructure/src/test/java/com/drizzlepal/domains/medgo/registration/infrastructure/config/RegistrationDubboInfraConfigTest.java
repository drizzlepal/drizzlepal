package com.drizzlepal.domains.medgo.registration.infrastructure.config;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RegistrationDubboInfraConfigTest {

    @Test
    void configBeanInstance() {
        RegistrationDubboInfraConfig config = new RegistrationDubboInfraConfig();
        TestIo.input("class", "RegistrationDubboInfraConfig");
        TestIo.output("instance", config);
        assertNotNull(config);
        assertTrue(config instanceof com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig);
    }

}
