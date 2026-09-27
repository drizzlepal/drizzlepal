package com.drizzlepal.domains.medgo.bootstrap;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DrizzlepalDomainsMedgoBootstrapTest {

    @Test
    void shouldLoadClass() {
        DrizzlepalDomainsMedgoBootstrap instance = new DrizzlepalDomainsMedgoBootstrap();
        TestIo.output("instance", instance);
        assertNotNull(instance);
    }

    @Test
    void shouldHaveSpringBootApplicationAnnotation() {
        TestIo.output("springBootApplication",
                DrizzlepalDomainsMedgoBootstrap.class.isAnnotationPresent(SpringBootApplication.class));
        TestIo.output("enableDubbo", DrizzlepalDomainsMedgoBootstrap.class.isAnnotationPresent(EnableDubbo.class));
        assertTrue(DrizzlepalDomainsMedgoBootstrap.class.isAnnotationPresent(SpringBootApplication.class));
        assertTrue(DrizzlepalDomainsMedgoBootstrap.class.isAnnotationPresent(EnableDubbo.class));
    }

    @Test
    void shouldExposeMainMethod() throws Exception {
        TestIo.output("mainMethodPresent",
                DrizzlepalDomainsMedgoBootstrap.class.getMethod("main", String[].class) != null);
        assertNotNull(DrizzlepalDomainsMedgoBootstrap.class.getMethod("main", String[].class));
    }

}