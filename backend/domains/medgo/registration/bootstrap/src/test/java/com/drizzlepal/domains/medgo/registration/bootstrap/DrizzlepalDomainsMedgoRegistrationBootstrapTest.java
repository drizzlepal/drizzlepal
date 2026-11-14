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

    @Test
    void shouldExecuteMainWithoutStartingServer() {
        try (org.mockito.MockedStatic<org.springframework.boot.SpringApplication> ignored = org.mockito.Mockito
                .mockStatic(org.springframework.boot.SpringApplication.class)) {
            TestIo.input("args", "empty");
            DrizzlepalDomainsMedgoRegistrationBootstrap.main(new String[0]);
            TestIo.output("mainExecuted", true);
            org.junit.jupiter.api.Assertions.assertTrue(true);
        }
    }

}
