package com.drizzlepal.domains.tool.infrastructure.config;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/** ToolSpringDocInfraConfig 分组 OpenAPI Bean 构造测试。 */
class ToolSpringDocInfraConfigTest {

    @Test
    void groupedOpenApi_built() {
        ToolSpringDocInfraConfig config = new ToolSpringDocInfraConfig();

        TestIo.input("group", "tool");
        Object group = config.toolGroupedOpenApi();
        TestIo.output("group", group);
        Assertions.assertNotNull(group);
    }
}
