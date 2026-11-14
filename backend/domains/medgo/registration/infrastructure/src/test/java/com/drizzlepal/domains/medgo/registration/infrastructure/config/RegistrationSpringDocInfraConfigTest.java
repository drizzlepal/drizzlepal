package com.drizzlepal.domains.medgo.registration.infrastructure.config;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RegistrationSpringDocInfraConfigTest {

    @Test
    void configBeanInstance() {
        RegistrationSpringDocInfraConfig config = new RegistrationSpringDocInfraConfig();
        TestIo.input("class", "RegistrationSpringDocInfraConfig");
        TestIo.output("instance", config);
        assertNotNull(config);
        Object group = config.registrationGroupedOpenApi();
        TestIo.output("group", group);
        assertNotNull(group);
    }

}
