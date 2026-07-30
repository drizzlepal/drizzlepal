package com.drizzlepal.domains.auth.bootstrap;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;

class DrizzlepalDomainsAuthBootstrapTest {

    @Test
    void testClassLoads() {
        DrizzlepalDomainsAuthBootstrap instance = new DrizzlepalDomainsAuthBootstrap();
        assertNotNull(instance);
    }

    @Test
    void testAnnotationsPresent() {
        assertTrue(DrizzlepalDomainsAuthBootstrap.class.isAnnotationPresent(SpringBootApplication.class));
        assertTrue(DrizzlepalDomainsAuthBootstrap.class.isAnnotationPresent(EnableDubbo.class));
    }

    @Test
    void testMainMethod() throws Exception {
        DrizzlepalDomainsAuthBootstrap.class.getMethod("main", String[].class);
    }

}
