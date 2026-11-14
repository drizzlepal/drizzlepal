package com.drizzlepal.domains.port.infrastructure.dataobject;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.port.infrastructure.persistence.dataobject.PortInfraDataObj;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/** {@link PortInfraDataObj} 单元测试：所有字段的 getter/setter 及继承字段。 */
class PortInfraDataObjTest {

    @Test
    void gettersAndSetters_shouldCoverAllFields() {
        PortInfraDataObj obj = new PortInfraDataObj();

        TestIo.input("id", "port-1");
        obj.setId("port-1");
        TestIo.output("id", obj.getId());
        assertEquals("port-1", obj.getId());

        TestIo.input("name", "AES 端口");
        obj.setName("AES 端口");
        TestIo.output("name", obj.getName());
        assertEquals("AES 端口", obj.getName());

        TestIo.input("code", "crypto.aes");
        obj.setCode("crypto.aes");
        TestIo.output("code", obj.getCode());
        assertEquals("crypto.aes", obj.getCode());

        TestIo.input("type", "INTERNAL");
        obj.setType("INTERNAL");
        TestIo.output("type", obj.getType());
        assertEquals("INTERNAL", obj.getType());

        TestIo.input("category", "CRYPTO");
        obj.setCategory("CRYPTO");
        TestIo.output("category", obj.getCategory());
        assertEquals("CRYPTO", obj.getCategory());

        TestIo.input("configJson", "{\"key\":\"abc\"}");
        obj.setConfigJson("{\"key\":\"abc\"}");
        TestIo.output("configJson", obj.getConfigJson());
        assertEquals("{\"key\":\"abc\"}", obj.getConfigJson());

        TestIo.input("enabled", true);
        obj.setEnabled(true);
        TestIo.output("enabled", obj.getEnabled());
        assertEquals(Boolean.TRUE, obj.getEnabled());

        // 继承自 BaseAuditDO
        TestIo.input("createdBy", "user-1");
        obj.setCreatedBy("user-1");
        TestIo.output("createdBy", obj.getCreatedBy());
        assertEquals("user-1", obj.getCreatedBy());

        TestIo.input("updatedBy", "user-2");
        obj.setUpdatedBy("user-2");
        TestIo.output("updatedBy", obj.getUpdatedBy());
        assertEquals("user-2", obj.getUpdatedBy());

        TestIo.input("deletedBy", "user-3");
        obj.setDeletedBy("user-3");
        TestIo.output("deletedBy", obj.getDeletedBy());
        assertEquals("user-3", obj.getDeletedBy());

        // 继承自 BaseDO
        LocalDateTime now = LocalDateTime.now();
        TestIo.input("createdAt", now);
        obj.setCreatedAt(now);
        TestIo.output("createdAt", obj.getCreatedAt());
        assertEquals(now, obj.getCreatedAt());

        TestIo.input("updatedAt", now);
        obj.setUpdatedAt(now);
        TestIo.output("updatedAt", obj.getUpdatedAt());
        assertEquals(now, obj.getUpdatedAt());

        TestIo.input("deletedAt", now);
        obj.setDeletedAt(now);
        TestIo.output("deletedAt", obj.getDeletedAt());
        assertEquals(now, obj.getDeletedAt());

        TestIo.input("deleted", true);
        obj.setDeleted(true);
        TestIo.output("deleted", obj.getDeleted());
        assertEquals(Boolean.TRUE, obj.getDeleted());

        assertNotNull(obj);
    }

    @Test
    void defaultValues_shouldBeNull() {
        PortInfraDataObj obj = new PortInfraDataObj();

        TestIo.input("defaultCheck", "new instance");
        TestIo.output("id", obj.getId());
        assertNull(obj.getId());

        TestIo.output("name", obj.getName());
        assertNull(obj.getName());

        TestIo.output("code", obj.getCode());
        assertNull(obj.getCode());

        TestIo.output("enabled", obj.getEnabled());
        assertNull(obj.getEnabled());

        TestIo.output("createdBy", obj.getCreatedBy());
        assertNull(obj.getCreatedBy());

        TestIo.output("deleted", obj.getDeleted());
        assertNull(obj.getDeleted());
    }
}
