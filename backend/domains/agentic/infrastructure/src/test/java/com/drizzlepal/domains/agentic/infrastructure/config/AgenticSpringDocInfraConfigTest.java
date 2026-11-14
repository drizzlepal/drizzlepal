package com.drizzlepal.domains.agentic.infrastructure.config;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/** Springdoc OpenAPI 分组配置测试。 */
class AgenticSpringDocInfraConfigTest {

    @Test
    void config_shouldBeInstantiable() {
        AgenticSpringDocInfraConfig config = new AgenticSpringDocInfraConfig();

        TestIo.input("config", "AgenticSpringDocInfraConfig");

        TestIo.output("configNotNull", config != null);

        assertNotNull(config);
    }
}
