package com.drizzlepal.domains.medgo.shift.bootstrap;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DrizzlepalDomainsMedgoShiftBootstrapTest {

    @Test
    void shouldLoadClass() {
        DrizzlepalDomainsMedgoShiftBootstrap instance = new DrizzlepalDomainsMedgoShiftBootstrap();
        TestIo.output("instance", instance);
        assertNotNull(instance);
    }

    @Test
    void shouldHaveSpringBootApplicationAnnotation() {
        TestIo.output("springBootApplication",
                DrizzlepalDomainsMedgoShiftBootstrap.class.isAnnotationPresent(SpringBootApplication.class));
        TestIo.output("enableDubbo", DrizzlepalDomainsMedgoShiftBootstrap.class.isAnnotationPresent(EnableDubbo.class));
        assertTrue(DrizzlepalDomainsMedgoShiftBootstrap.class.isAnnotationPresent(SpringBootApplication.class));
        assertTrue(DrizzlepalDomainsMedgoShiftBootstrap.class.isAnnotationPresent(EnableDubbo.class));
    }

    @Test
    void shouldExposeMainMethod() throws Exception {
        TestIo.output("mainMethodPresent",
                DrizzlepalDomainsMedgoShiftBootstrap.class.getMethod("main", String[].class) != null);
        assertNotNull(DrizzlepalDomainsMedgoShiftBootstrap.class.getMethod("main", String[].class));
    }

    @Test
    void shouldExecuteMainWithoutStartingServer() {
        try (org.mockito.MockedStatic<org.springframework.boot.SpringApplication> ignored = org.mockito.Mockito
                .mockStatic(org.springframework.boot.SpringApplication.class)) {
            TestIo.input("args", "empty");
            DrizzlepalDomainsMedgoShiftBootstrap.main(new String[0]);
            TestIo.output("mainExecuted", true);
            org.junit.jupiter.api.Assertions.assertTrue(true);
        }
    }

}
