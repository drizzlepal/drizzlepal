package com.drizzlepal.domains.port.infrastructure.config;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/** {@link PortDubboInfraConfig} 单元测试：配置类实例化与 Dubbo 消费 Bean 方法。 */
class PortDubboInfraConfigTest {

    @Test
    void config_shouldInstantiate() {
        TestIo.input("config", "PortDubboInfraConfig");
        PortDubboInfraConfig config = new PortDubboInfraConfig();
        TestIo.output("config", "not null");

        assertNotNull(config);
    }

    @Test
    void authApiService_shouldReturnReferenceBean() {
        PortDubboInfraConfig config = new PortDubboInfraConfig();

        TestIo.input("config", "PortDubboInfraConfig");
        Object bean = config.authApiService();
        TestIo.output("bean", "ReferenceBean");

        assertNotNull(bean);
    }

}