package com.drizzlepal.domains.port.infrastructure.config;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.port.application.service.PortAppService;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@link PortAppInfraConfig} 单元测试：portAppService Bean 方法。 */
class PortAppInfraConfigTest {

    @Test
    void portAppService_shouldReturnInstance() {
        PortAppInfraConfig config = new PortAppInfraConfig();

        TestIo.input("config", "PortAppInfraConfig");
        PortAppService service = config.portAppService(null, null, null);
        TestIo.output("service", "not null");

        assertNotNull(service);
        assertTrue(service instanceof PortAppService);
    }
}
