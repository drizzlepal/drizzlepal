package com.drizzlepal.domains.agentic.bootstrap;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DrizzlepalDomainsAgenticBootstrapTest {

    @Test
    void shouldLoadClassAndAnnotations() {
        DrizzlepalDomainsAgenticBootstrap instance = new DrizzlepalDomainsAgenticBootstrap();
        TestIo.input("class", "DrizzlepalDomainsAgenticBootstrap");
        TestIo.output("instance", instance);
        assertNotNull(instance);
        assertTrue(DrizzlepalDomainsAgenticBootstrap.class.isAnnotationPresent(SpringBootApplication.class));
    }

    @Test
    void shouldExecuteMainWithoutStartingServer() {
        try (org.mockito.MockedStatic<org.springframework.boot.SpringApplication> ignored = org.mockito.Mockito
                .mockStatic(org.springframework.boot.SpringApplication.class)) {
            TestIo.input("args", "empty");
            DrizzlepalDomainsAgenticBootstrap.main(new String[0]);
            TestIo.output("mainExecuted", true);
            assertTrue(true);
        }
    }

}
