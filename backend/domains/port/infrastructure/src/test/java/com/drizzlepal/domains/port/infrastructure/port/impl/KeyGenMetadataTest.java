package com.drizzlepal.domains.port.infrastructure.port.impl;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.port.domain.model.enums.PortCategoryDomainEnum;
import com.drizzlepal.domains.port.domain.model.enums.PortTypeDomainEnum;
import com.drizzlepal.domains.port.infrastructure.port.KeyGenInfraPort;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@link KeyGenInfraPort} 元数据 getter 单测。 */
class KeyGenMetadataTest {

    @Test
    void metadata_shouldReturnExpected() {
        KeyGenInfraPort port = new KeyGenInfraPort();

        TestIo.input("port", "KeyGenInfraPort");
        TestIo.output("category", port.getCategory());
        TestIo.output("type", port.getType());
        TestIo.output("code", port.getCode());
        TestIo.output("name", port.getName());
        TestIo.output("description", port.getDescription());
        TestIo.output("configSchema", port.getConfigSchema());

        assertEquals(PortCategoryDomainEnum.CRYPTO, port.getCategory());
        assertEquals(PortTypeDomainEnum.INTERNAL, port.getType());
        assertEquals("crypto.keygen", port.getCode());
        assertEquals("密钥生成", port.getName());
        org.junit.jupiter.api.Assertions.assertNotNull(port.getDescription());
        org.junit.jupiter.api.Assertions.assertNotNull(port.getConfigSchema());
    }

}
