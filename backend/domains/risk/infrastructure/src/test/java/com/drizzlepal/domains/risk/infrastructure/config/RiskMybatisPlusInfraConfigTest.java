package com.drizzlepal.domains.risk.infrastructure.config;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/** RiskMybatisPlusInfraConfig 单元测试：覆盖配置类实例化。 */
class RiskMybatisPlusInfraConfigTest {

    @Test
    void config_shouldInstantiate() {
        TestIo.input("class", "RiskMybatisPlusInfraConfig");
        RiskMybatisPlusInfraConfig config = new RiskMybatisPlusInfraConfig();
        TestIo.output("notNull", config != null);
        org.junit.jupiter.api.Assertions.assertNotNull(config);
    }

}
