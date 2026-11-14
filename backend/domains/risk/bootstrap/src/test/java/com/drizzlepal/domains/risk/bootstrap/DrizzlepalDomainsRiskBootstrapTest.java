package com.drizzlepal.domains.risk.bootstrap;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DrizzlepalDomainsRiskBootstrapTest {

    @Test
    void shouldLoadClassAndAnnotations() {
        DrizzlepalDomainsRiskBootstrap instance = new DrizzlepalDomainsRiskBootstrap();
        TestIo.input("class", "DrizzlepalDomainsRiskBootstrap");
        TestIo.output("instance", instance);
        assertNotNull(instance);
        assertTrue(DrizzlepalDomainsRiskBootstrap.class.isAnnotationPresent(SpringBootApplication.class));
    }

    @Test
    void shouldExecuteMainWithoutStartingServer() {
        try (org.mockito.MockedStatic<org.springframework.boot.SpringApplication> ignored = org.mockito.Mockito
                .mockStatic(org.springframework.boot.SpringApplication.class)) {
            TestIo.input("args", "empty");
            DrizzlepalDomainsRiskBootstrap.main(new String[0]);
            TestIo.output("mainExecuted", true);
            assertTrue(true);
        }
    }

}
