package com.drizzlepal.gateway.bootstrap;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class GatewayBootstrapTest {

    @Test
    void shouldLoadClassAndAnnotations() {
        GatewayBootstrap instance = new GatewayBootstrap();
        TestIo.input("class", "GatewayBootstrap");
        TestIo.output("instance", instance);
        assertNotNull(instance);
        assertTrue(GatewayBootstrap.class.isAnnotationPresent(SpringBootApplication.class));
    }

    @Test
    void shouldExecuteMainWithoutStartingServer() {
        try (org.mockito.MockedStatic<org.springframework.boot.SpringApplication> ignored = org.mockito.Mockito
                .mockStatic(org.springframework.boot.SpringApplication.class)) {
            TestIo.input("args", "empty");
            GatewayBootstrap.main(new String[0]);
            TestIo.output("mainExecuted", true);
            assertTrue(true);
        }
    }

}
