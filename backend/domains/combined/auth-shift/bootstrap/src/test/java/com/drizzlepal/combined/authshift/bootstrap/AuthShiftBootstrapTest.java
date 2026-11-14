package com.drizzlepal.combined.authshift.bootstrap;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class AuthShiftBootstrapTest {

    @Test
    void shouldLoadClassAndAnnotations() {
        AuthShiftBootstrap instance = new AuthShiftBootstrap();
        TestIo.input("class", "AuthShiftBootstrap");
        TestIo.output("instance", instance);
        assertNotNull(instance);
        assertTrue(AuthShiftBootstrap.class.isAnnotationPresent(SpringBootApplication.class));
    }

    @Test
    void shouldExecuteMainWithoutStartingServer() {
        try (org.mockito.MockedStatic<org.springframework.boot.SpringApplication> ignored = org.mockito.Mockito
                .mockStatic(org.springframework.boot.SpringApplication.class)) {
            TestIo.input("args", "empty");
            AuthShiftBootstrap.main(new String[0]);
            TestIo.output("mainExecuted", true);
            assertTrue(true);
        }
    }

}
