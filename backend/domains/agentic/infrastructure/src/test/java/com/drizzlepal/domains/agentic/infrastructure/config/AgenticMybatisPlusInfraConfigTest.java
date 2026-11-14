package com.drizzlepal.domains.agentic.infrastructure.config;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/** MyBatis-Plus 配置测试。 */
class AgenticMybatisPlusInfraConfigTest {

    @Test
    void config_shouldBeInstantiable() {
        AgenticMybatisPlusInfraConfig config = new AgenticMybatisPlusInfraConfig();

        TestIo.input("config", "AgenticMybatisPlusInfraConfig");

        TestIo.output("configNotNull", config != null);

        assertNotNull(config);
    }
}
