package com.drizzlepal.domains.audit.bootstrap;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DrizzlepalDomainsAuditBootstrapTest {

    @Test
    void shouldLoadClassAndAnnotations() {
        DrizzlepalDomainsAuditBootstrap instance = new DrizzlepalDomainsAuditBootstrap();
        TestIo.input("class", "DrizzlepalDomainsAuditBootstrap");
        TestIo.output("instance", instance);
        assertNotNull(instance);
        assertTrue(DrizzlepalDomainsAuditBootstrap.class.isAnnotationPresent(SpringBootApplication.class));
    }

    @Test
    void shouldExecuteMainWithoutStartingServer() {
        try (org.mockito.MockedStatic<org.springframework.boot.SpringApplication> ignored = org.mockito.Mockito
                .mockStatic(org.springframework.boot.SpringApplication.class)) {
            TestIo.input("args", "empty");
            DrizzlepalDomainsAuditBootstrap.main(new String[0]);
            TestIo.output("mainExecuted", true);
            assertTrue(true);
        }
    }

}
