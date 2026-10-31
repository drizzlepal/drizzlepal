package com.drizzlepal.domains.medgo.staffing.bootstrap;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DrizzlepalDomainsMedgoStaffingBootstrapTest {

    @Test
    void shouldLoadClass() {
        DrizzlepalDomainsMedgoStaffingBootstrap instance = new DrizzlepalDomainsMedgoStaffingBootstrap();
        TestIo.output("instance", instance);
        assertNotNull(instance);
    }

    @Test
    void shouldHaveSpringBootApplicationAnnotation() {
        TestIo.output("springBootApplication",
                DrizzlepalDomainsMedgoStaffingBootstrap.class.isAnnotationPresent(SpringBootApplication.class));
        TestIo.output("enableDubbo",
                DrizzlepalDomainsMedgoStaffingBootstrap.class.isAnnotationPresent(EnableDubbo.class));
        assertTrue(DrizzlepalDomainsMedgoStaffingBootstrap.class.isAnnotationPresent(SpringBootApplication.class));
        assertTrue(DrizzlepalDomainsMedgoStaffingBootstrap.class.isAnnotationPresent(EnableDubbo.class));
    }

    @Test
    void shouldExposeMainMethod() throws Exception {
        TestIo.output("mainMethodPresent",
                DrizzlepalDomainsMedgoStaffingBootstrap.class.getMethod("main", String[].class) != null);
        assertNotNull(DrizzlepalDomainsMedgoStaffingBootstrap.class.getMethod("main", String[].class));
    }

}