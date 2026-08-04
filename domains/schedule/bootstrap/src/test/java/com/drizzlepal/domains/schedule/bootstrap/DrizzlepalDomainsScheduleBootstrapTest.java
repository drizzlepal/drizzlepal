package com.drizzlepal.domains.schedule.bootstrap;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DrizzlepalDomainsScheduleBootstrapTest {

    @Test
    void shouldLoadClass() {
        DrizzlepalDomainsScheduleBootstrap instance = new DrizzlepalDomainsScheduleBootstrap();
        TestIo.output("instance", instance);
        assertNotNull(instance);
    }

    @Test
    void shouldHaveSpringBootApplicationAnnotation() {
        TestIo.output("springBootApplication",
                DrizzlepalDomainsScheduleBootstrap.class.isAnnotationPresent(SpringBootApplication.class));
        TestIo.output("enableDubbo", DrizzlepalDomainsScheduleBootstrap.class.isAnnotationPresent(EnableDubbo.class));
        assertTrue(DrizzlepalDomainsScheduleBootstrap.class.isAnnotationPresent(SpringBootApplication.class));
        assertTrue(DrizzlepalDomainsScheduleBootstrap.class.isAnnotationPresent(EnableDubbo.class));
    }

    @Test
    void shouldExposeMainMethod() throws Exception {
        TestIo.output("mainMethodPresent",
                DrizzlepalDomainsScheduleBootstrap.class.getMethod("main", String[].class) != null);
        assertNotNull(DrizzlepalDomainsScheduleBootstrap.class.getMethod("main", String[].class));
    }

}
