package com.drizzlepal.domains.agentic.infrastructure.config;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/** Dubbo 配置测试。 */
class AgenticDubboInfraConfigTest {

    @Test
    void config_shouldBeInstantiable() {
        AgenticDubboInfraConfig config = new AgenticDubboInfraConfig();

        TestIo.input("config", "AgenticDubboInfraConfig");

        TestIo.output("configNotNull", config != null);

        assertNotNull(config);
    }
}
