package com.drizzlepal.domains.port.infrastructure.port.impl;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.port.domain.model.enums.PortCategoryDomainEnum;
import com.drizzlepal.domains.port.domain.model.enums.PortTypeDomainEnum;
import com.drizzlepal.domains.port.infrastructure.port.ChaCha20InfraPort;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@link ChaCha20InfraPort} 元数据 getter 单测。 */
class ChaCha20MetadataTest {

    @Test
    void metadata_shouldReturnExpected() {
        ChaCha20InfraPort port = new ChaCha20InfraPort();

        TestIo.input("port", "ChaCha20InfraPort");
        TestIo.output("category", port.getCategory());
        TestIo.output("type", port.getType());
        TestIo.output("code", port.getCode());
        TestIo.output("name", port.getName());
        TestIo.output("description", port.getDescription());
        TestIo.output("configSchema", port.getConfigSchema());

        assertEquals(PortCategoryDomainEnum.CRYPTO, port.getCategory());
        assertEquals(PortTypeDomainEnum.INTERNAL, port.getType());
        assertEquals("crypto.chacha20", port.getCode());
        assertEquals("ChaCha20 对称加密", port.getName());
        org.junit.jupiter.api.Assertions.assertNotNull(port.getDescription());
        assertNotNull(port.getConfigSchema());
    }

    private void assertNotNull(String schema) {
        org.junit.jupiter.api.Assertions.assertNotNull(schema);
    }

}
