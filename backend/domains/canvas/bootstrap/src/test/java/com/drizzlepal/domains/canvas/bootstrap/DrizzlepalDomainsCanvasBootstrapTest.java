package com.drizzlepal.domains.canvas.bootstrap;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 画布域启动类单测。 */
class DrizzlepalDomainsCanvasBootstrapTest {

    @Test
    void shouldLoadClassAndAnnotation() {
        DrizzlepalDomainsCanvasBootstrap instance = new DrizzlepalDomainsCanvasBootstrap();
        TestIo.output("instance", instance);
        assertNotNull(instance);
        assertTrue(DrizzlepalDomainsCanvasBootstrap.class.isAnnotationPresent(SpringBootApplication.class));
    }

    @Test
    void shouldExposeMainMethod() throws Exception {
        TestIo.output("mainMethodPresent", true);
        assertNotNull(DrizzlepalDomainsCanvasBootstrap.class.getMethod("main", String[].class));
    }

    @Test
    void shouldExecuteMainWithoutStartingServer() {
        try (MockedStatic<SpringApplication> ignored = Mockito.mockStatic(SpringApplication.class)) {
            TestIo.input("args", "empty");
            DrizzlepalDomainsCanvasBootstrap.main(new String[0]);
            TestIo.output("mainExecuted", true);
            assertTrue(true);
        }
    }

}
