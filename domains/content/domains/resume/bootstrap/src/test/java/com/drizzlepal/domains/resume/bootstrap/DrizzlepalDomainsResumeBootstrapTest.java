package com.drizzlepal.domains.resume.bootstrap;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 简历域启动类单测（仅校验注解与 main 方法存在）。 */
class DrizzlepalDomainsResumeBootstrapTest {

    @Test
    void shouldLoadClass() {
        DrizzlepalDomainsResumeBootstrap instance = new DrizzlepalDomainsResumeBootstrap();
        TestIo.output("instance", instance);
        assertNotNull(instance);
    }

    @Test
    void shouldHaveSpringBootApplicationAnnotation() {
        TestIo.output("springBootApplication",
                DrizzlepalDomainsResumeBootstrap.class.isAnnotationPresent(SpringBootApplication.class));
        assertTrue(DrizzlepalDomainsResumeBootstrap.class.isAnnotationPresent(SpringBootApplication.class));
    }

    @Test
    void shouldExposeMainMethod() throws Exception {
        TestIo.output("mainMethodPresent",
                DrizzlepalDomainsResumeBootstrap.class.getMethod("main", String[].class) != null);
        assertNotNull(DrizzlepalDomainsResumeBootstrap.class.getMethod("main", String[].class));
    }

}
