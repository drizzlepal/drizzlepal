package com.drizzlepal.domains.tool.bootstrap;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DrizzlepalDomainsToolBootstrapTest {

    @Test
    void shouldLoadClassAndAnnotations() {
        DrizzlepalDomainsToolBootstrap instance = new DrizzlepalDomainsToolBootstrap();
        TestIo.input("class", "DrizzlepalDomainsToolBootstrap");
        TestIo.output("instance", instance);
        assertNotNull(instance);
        assertTrue(DrizzlepalDomainsToolBootstrap.class.isAnnotationPresent(SpringBootApplication.class));
    }

    @Test
    void shouldExecuteMainWithoutStartingServer() {
        try (org.mockito.MockedStatic<org.springframework.boot.SpringApplication> ignored = org.mockito.Mockito
                .mockStatic(org.springframework.boot.SpringApplication.class)) {
            TestIo.input("args", "empty");
            DrizzlepalDomainsToolBootstrap.main(new String[0]);
            TestIo.output("mainExecuted", true);
            assertTrue(true);
        }
    }

}
