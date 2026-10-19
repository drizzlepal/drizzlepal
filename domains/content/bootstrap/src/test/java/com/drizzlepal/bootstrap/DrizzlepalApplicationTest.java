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

}
