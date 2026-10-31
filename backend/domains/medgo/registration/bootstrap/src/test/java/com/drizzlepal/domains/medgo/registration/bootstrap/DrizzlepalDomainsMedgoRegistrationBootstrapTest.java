package com.drizzlepal.domains.medgo.registration.bootstrap;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DrizzlepalDomainsMedgoRegistrationBootstrapTest {

    @Test
    void shouldLoadClass() {
        DrizzlepalDomainsMedgoRegistrationBootstrap instance = new DrizzlepalDomainsMedgoRegistrationBootstrap();
        TestIo.output("instance", instance);
        assertNotNull(instance);
    }

    @Test
    void shouldHaveSpringBootApplicationAnnotation() {
        TestIo.output("springBootApplication",
                DrizzlepalDomainsMedgoRegistrationBootstrap.class.isAnnotationPresent(SpringBootApplication.class));
        TestIo.output("enableDubbo",
                DrizzlepalDomainsMedgoRegistrationBootstrap.class.isAnnotationPresent(EnableDubbo.class));
        assertTrue(DrizzlepalDomainsMedgoRegistrationBootstrap.class.isAnnotationPresent(SpringBootApplication.class));
        assertTrue(DrizzlepalDomainsMedgoRegistrationBootstrap.class.isAnnotationPresent(EnableDubbo.class));
    }

    @Test
    void shouldExposeMainMethod() throws Exception {
        TestIo.output("mainMethodPresent",
                DrizzlepalDomainsMedgoRegistrationBootstrap.class.getMethod("main", String[].class) != null);
        assertNotNull(DrizzlepalDomainsMedgoRegistrationBootstrap.class.getMethod("main", String[].class));
    }

}