package com.drizzlepal.domains.port.infrastructure.port.impl;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.port.infrastructure.port.AbstractCryptoInfraPort;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** {@link AbstractCryptoInfraPort} 单元测试：通过子类验证抽象基类契约。 */
class AbstractCryptoInfraPortTest {

    private static class TestPort extends AbstractCryptoInfraPort {
        @Override
        public Map<String, Object> execute(Map<String, Object> input, Map<String, Object> config) {
            return Map.of("ok", true);
        }

        @Override
        public com.drizzlepal.domains.port.domain.model.enums.PortCategoryDomainEnum getCategory() {
            return com.drizzlepal.domains.port.domain.model.enums.PortCategoryDomainEnum.CRYPTO;
        }

        @Override
        public com.drizzlepal.domains.port.domain.model.enums.PortTypeDomainEnum getType() {
            return com.drizzlepal.domains.port.domain.model.enums.PortTypeDomainEnum.INTERNAL;
        }

        @Override
        public String getCode() {
            return "test";
        }

        @Override
        public String getName() {
            return "Test";
        }

        @Override
        public String getDescription() {
            return "Test";
        }

        @Override
        public String getConfigSchema() {
            return "{}";
        }
    }

    @Test
    void execute_shouldReturnResult() {
        AbstractCryptoInfraPort port = new TestPort();

        TestIo.input("input", Map.of("data", "test"));
        Map<String, Object> result = port.execute(Map.of("data", "test"), Map.of());
        TestIo.output("result", result.get("ok"));

        assertNotNull(result);
        assertEquals(Boolean.TRUE, result.get("ok"));
    }

    @Test
    void getCode_andGetName_shouldReturnExpected() {
        AbstractCryptoInfraPort port = new TestPort();

        TestIo.input("port", "AbstractCryptoInfraPort");
        TestIo.output("code", port.getCode());
        TestIo.output("name", port.getName());

        assertEquals("test", port.getCode());
        assertEquals("Test", port.getName());
    }

    @Test
    void getCategory_andGetType_shouldReturnExpected() {
        AbstractCryptoInfraPort port = new TestPort();

        TestIo.input("port", "AbstractCryptoInfraPort");
        TestIo.output("category", port.getCategory());
        TestIo.output("type", port.getType());

        assertEquals(com.drizzlepal.domains.port.domain.model.enums.PortCategoryDomainEnum.CRYPTO, port.getCategory());
        assertEquals(com.drizzlepal.domains.port.domain.model.enums.PortTypeDomainEnum.INTERNAL, port.getType());
    }

    @Test
    void getDescription_andGetConfigSchema_shouldReturnExpected() {
        AbstractCryptoInfraPort port = new TestPort();

        TestIo.input("port", "AbstractCryptoInfraPort");
        TestIo.output("description", port.getDescription());
        TestIo.output("configSchema", port.getConfigSchema());

        assertEquals("Test", port.getDescription());
        assertEquals("{}", port.getConfigSchema());
    }
}
