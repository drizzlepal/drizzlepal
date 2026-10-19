package com.drizzlepal.domains.tag.bootstrap;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DrizzlepalDomainsTagBootstrapTest {

    @Test
    void shouldLoadClass() {
        DrizzlepalDomainsTagBootstrap instance = new DrizzlepalDomainsTagBootstrap();
        // 纯构造型用例，无输入
        TestIo.output("instance", instance);
        assertNotNull(instance);
    }

    @Test
    void shouldHaveSpringBootApplicationAnnotation() {
        // 纯注解断言，无输入
        TestIo.output("springBootApplication",
                DrizzlepalDomainsTagBootstrap.class.isAnnotationPresent(SpringBootApplication.class));
        TestIo.output("enableDubbo", DrizzlepalDomainsTagBootstrap.class.isAnnotationPresent(EnableDubbo.class));
        assertTrue(DrizzlepalDomainsTagBootstrap.class.isAnnotationPresent(SpringBootApplication.class));
        assertTrue(DrizzlepalDomainsTagBootstrap.class.isAnnotationPresent(EnableDubbo.class));
    }

    @Test
    void shouldExposeMainMethod() throws Exception {
        // 纯反射断言，无输入
        TestIo.output("mainMethodPresent",
                DrizzlepalDomainsTagBootstrap.class.getMethod("main", String[].class) != null);
        assertNotNull(DrizzlepalDomainsTagBootstrap.class.getMethod("main", String[].class));
    }

}
