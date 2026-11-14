package com.drizzlepal.domains.tool.infrastructure.config;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/** ToolMybatisPlusInfraConfig 仅承载 @MapperScan，实例化即覆盖。 */
class ToolMybatisPlusInfraConfigTest {

    @Test
    void config_instantiated() {
        TestIo.input("class", ToolMybatisPlusInfraConfig.class.getName());
        ToolMybatisPlusInfraConfig config = new ToolMybatisPlusInfraConfig();
        TestIo.output("instance", config);
        Assertions.assertNotNull(config);
    }
}
