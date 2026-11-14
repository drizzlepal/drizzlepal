package com.drizzlepal.domains.port.infrastructure.assembler;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.port.domain.model.aggregate.PortDomainAggregate;
import com.drizzlepal.domains.port.domain.model.enums.PortCategoryDomainEnum;
import com.drizzlepal.domains.port.domain.model.enums.PortTypeDomainEnum;
import com.drizzlepal.domains.port.domain.model.valueobject.PortIdDomainValueObj;
import com.drizzlepal.domains.port.infrastructure.persistence.dataobject.PortInfraDataObj;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@link PortInfraAssembler} 单元测试：领域对象与数据对象互转。 */
class PortInfraAssemblerTest {

    private final PortInfraAssembler assembler = new PortInfraAssembler();

    @Test
    void toDomain_null_shouldReturnNull() {
        TestIo.input("dataObject", "null");
        PortDomainAggregate result = assembler.toDomain(null);
        TestIo.output("result", "null");
        assertNull(result);
    }

    @Test
    void toDomain_shouldMapAllFields() {
        PortInfraDataObj dataObject = new PortInfraDataObj();
        dataObject.setId("port-1");
        dataObject.setName("AES 端口");
        dataObject.setCode("crypto.aes");
        dataObject.setType("INTERNAL");
        dataObject.setCategory("CRYPTO");
        dataObject.setConfigJson("{\"key\":\"abc\"}");
        dataObject.setEnabled(true);
        dataObject.setCreatedBy("user-1");
        dataObject.setUpdatedBy("user-2");
        dataObject.setDeletedBy("user-3");
        dataObject.setDeleted(false);
        LocalDateTime now = LocalDateTime.now();
        dataObject.setCreatedAt(now);
        dataObject.setUpdatedAt(now);
        dataObject.setDeletedAt(now);

        TestIo.input("dataObject.id", dataObject.getId());
        PortDomainAggregate result = assembler.toDomain(dataObject);
        TestIo.output("result.name", result.getName());

        assertNotNull(result);
        assertEquals("port-1", result.getId().getValue());
        assertEquals("AES 端口", result.getName());
        assertEquals("crypto.aes", result.getCode());
        assertEquals(PortTypeDomainEnum.INTERNAL, result.getType());
        assertEquals(PortCategoryDomainEnum.CRYPTO, result.getCategory());
        assertEquals("{\"key\":\"abc\"}", result.getConfigJson());
        assertTrue(result.getEnabled());
        assertEquals("user-1", result.getCreatedBy());
        assertEquals("user-2", result.getUpdatedBy());
        assertEquals("user-3", result.getDeletedBy());
        assertEquals(now, result.getCreatedAt());
        assertEquals(now, result.getUpdatedAt());
        assertEquals(now, result.getDeletedAt());
    }

    @Test
    void toDataObject_shouldMapAllFields() {
        PortDomainAggregate port = new PortDomainAggregate(
                PortIdDomainValueObj.of("port-1"), "AES 端口", "crypto.aes",
                PortTypeDomainEnum.INTERNAL, PortCategoryDomainEnum.CRYPTO,
                "{\"key\":\"abc\"}", true);
        port.setCreatedBy("user-1");
        port.setUpdatedBy("user-2");
        port.setDeletedBy("user-3");

        TestIo.input("port.id", port.getId().getValue());
        PortInfraDataObj result = assembler.toDataObject(port);
        TestIo.output("result.name", result.getName());

        assertNotNull(result);
        assertEquals("port-1", result.getId());
        assertEquals("AES 端口", result.getName());
        assertEquals("INTERNAL", result.getType());
        assertEquals("CRYPTO", result.getCategory());
        assertEquals("{\"key\":\"abc\"}", result.getConfigJson());
        assertTrue(result.getEnabled());
    }
}
