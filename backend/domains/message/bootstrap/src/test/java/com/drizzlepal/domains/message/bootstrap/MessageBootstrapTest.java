package com.drizzlepal.domains.message.bootstrap;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class MessageBootstrapTest {

    @Test
    void shouldLoadClassAndAnnotations() {
        MessageBootstrap instance = new MessageBootstrap();
        TestIo.input("class", "MessageBootstrap");
        TestIo.output("instance", instance);
        assertNotNull(instance);
        assertTrue(MessageBootstrap.class.isAnnotationPresent(SpringBootApplication.class));
    }

    @Test
    void shouldExecuteMainWithoutStartingServer() {
        try (org.mockito.MockedStatic<org.springframework.boot.SpringApplication> ignored = org.mockito.Mockito
                .mockStatic(org.springframework.boot.SpringApplication.class)) {
            TestIo.input("args", "empty");
            MessageBootstrap.main(new String[0]);
            TestIo.output("mainExecuted", true);
            assertTrue(true);
        }
    }

}
