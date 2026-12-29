package com.drizzlepal.domains.port.infrastructure.port.impl;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.port.domain.model.enums.PortCategoryDomainEnum;
import com.drizzlepal.domains.port.domain.model.enums.PortTypeDomainEnum;
import com.drizzlepal.domains.port.infrastructure.port.EcdsaInfraPort;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@link EcdsaInfraPort} 元数据 getter 单测。 */
class EcdsaMetadataTest {

    @Test
    void metadata_shouldReturnExpected() {
        EcdsaInfraPort port = new EcdsaInfraPort();

        TestIo.input("port", "EcdsaInfraPort");
        TestIo.output("category", port.getCategory());
        TestIo.output("type", port.getType());
        TestIo.output("code", port.getCode());
        TestIo.output("name", port.getName());
        TestIo.output("description", port.getDescription());
        TestIo.output("configSchema", port.getConfigSchema());

        assertEquals(PortCategoryDomainEnum.CRYPTO, port.getCategory());
        assertEquals(PortTypeDomainEnum.INTERNAL, port.getType());
        assertEquals("crypto.ecdsa", port.getCode());
        assertEquals("ECDSA 椭圆曲线签名", port.getName());
        org.junit.jupiter.api.Assertions.assertNotNull(port.getDescription());
        assertNotNull(port.getConfigSchema());
    }

    private void assertNotNull(String schema) {
        org.junit.jupiter.api.Assertions.assertNotNull(schema);
    }

}
