package com.drizzlepal.bootstrap;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

class DrizzlepalApplicationTest {

    @Test
    void testInstantiation() {
        DrizzlepalApplication application = new DrizzlepalApplication();
        // 纯构造型用例，无输入
        TestIo.output("application", application);
        assertNotNull(application);
    }

    @Test
    void shouldExecuteMainWithoutStartingServer() {
        try (org.mockito.MockedStatic<org.springframework.boot.SpringApplication> ignored = org.mockito.Mockito
                .mockStatic(org.springframework.boot.SpringApplication.class)) {
            TestIo.input("args", "empty");
            DrizzlepalApplication.main(new String[0]);
            TestIo.output("mainExecuted", true);
            org.junit.jupiter.api.Assertions.assertTrue(true);
        }
    }

}
