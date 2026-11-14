package com.drizzlepal.domains.auth.bootstrap;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import com.drizzlepal.commons.test.TestIo;

class DrizzlepalDomainsAuthBootstrapTest {

    @Test
    void testClassLoads() {
        DrizzlepalDomainsAuthBootstrap instance = new DrizzlepalDomainsAuthBootstrap();
        // 纯构造型用例，无输入
        TestIo.output("instance", instance);
        assertNotNull(instance);
    }

    @Test
    void testAnnotationsPresent() {
        // 纯注解断言，无输入
        TestIo.output("springBootApplication",
                DrizzlepalDomainsAuthBootstrap.class.isAnnotationPresent(SpringBootApplication.class));
        TestIo.output("enableDubbo", DrizzlepalDomainsAuthBootstrap.class.isAnnotationPresent(EnableDubbo.class));
        assertTrue(DrizzlepalDomainsAuthBootstrap.class.isAnnotationPresent(SpringBootApplication.class));
        assertTrue(DrizzlepalDomainsAuthBootstrap.class.isAnnotationPresent(EnableDubbo.class));
    }

    @Test
    void testMainMethod() throws Exception {
        // 纯反射断言，无输入
        TestIo.output("mainMethodPresent",
                DrizzlepalDomainsAuthBootstrap.class.getMethod("main", String[].class) != null);
        DrizzlepalDomainsAuthBootstrap.class.getMethod("main", String[].class);
    }

    @Test
    void testMainExecutesWithoutStartingServer() {
        try (org.mockito.MockedStatic<org.springframework.boot.SpringApplication> ignored = org.mockito.Mockito
                .mockStatic(org.springframework.boot.SpringApplication.class)) {
            TestIo.input("args", "empty");
            DrizzlepalDomainsAuthBootstrap.main(new String[0]);
            TestIo.output("mainExecuted", true);
            assertNotNull(ignored);
        }
    }

}
