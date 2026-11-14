package com.drizzlepal.domains.port.infrastructure.config;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/** {@link PortMybatisPlusInfraConfig} 单元测试：配置类实例化。 */
class PortMybatisPlusInfraConfigTest {

    @Test
    void config_shouldInstantiate() {
        TestIo.input("config", "PortMybatisPlusInfraConfig");
        PortMybatisPlusInfraConfig config = new PortMybatisPlusInfraConfig();
        TestIo.output("config", "not null");

        assertNotNull(config);
    }
}
