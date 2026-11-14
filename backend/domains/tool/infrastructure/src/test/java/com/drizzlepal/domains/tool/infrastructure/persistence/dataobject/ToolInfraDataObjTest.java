package com.drizzlepal.domains.tool.infrastructure.persistence.dataobject;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/** 工具数据对象 getter/setter 与审计字段往返测试。 */
class ToolInfraDataObjTest {

    @Test
    void getterSetter_roundtrip() {
        ToolInfraDataObj obj = new ToolInfraDataObj();
        LocalDateTime now = LocalDateTime.of(2026, 11, 13, 10, 30);

        TestIo.input("id", "tool-1");
        obj.setId("tool-1");
        TestIo.output("id", obj.getId());
        Assertions.assertEquals("tool-1", obj.getId());

        TestIo.input("code", "id-photo");
        obj.setCode("id-photo");
        TestIo.output("code", obj.getCode());
        Assertions.assertEquals("id-photo", obj.getCode());

        TestIo.input("name", "证件照");
        obj.setName("证件照");
        TestIo.output("name", obj.getName());
        Assertions.assertEquals("证件照", obj.getName());

        TestIo.input("description", "标准尺寸证件照");
        obj.setDescription("标准尺寸证件照");
        TestIo.output("description", obj.getDescription());
        Assertions.assertEquals("标准尺寸证件照", obj.getDescription());

        TestIo.input("category", "IMAGE");
        obj.setCategory("IMAGE");
        TestIo.output("category", obj.getCategory());
        Assertions.assertEquals("IMAGE", obj.getCategory());

        TestIo.input("icon", "icon.svg");
        obj.setIcon("icon.svg");
        TestIo.output("icon", obj.getIcon());
        Assertions.assertEquals("icon.svg", obj.getIcon());

        TestIo.input("enabled", true);
        obj.setEnabled(true);
        TestIo.output("enabled", obj.getEnabled());
        Assertions.assertTrue(obj.getEnabled());

        TestIo.input("sortOrder", 5);
        obj.setSortOrder(5);
        TestIo.output("sortOrder", obj.getSortOrder());
        Assertions.assertEquals(Integer.valueOf(5), obj.getSortOrder());

        TestIo.input("builtIn", false);
        obj.setBuiltIn(false);
        TestIo.output("builtIn", obj.getBuiltIn());
        Assertions.assertFalse(obj.getBuiltIn());

        TestIo.input("createdBy", "user-1");
        obj.setCreatedBy("user-1");
        TestIo.output("createdBy", obj.getCreatedBy());
        Assertions.assertEquals("user-1", obj.getCreatedBy());

        TestIo.input("updatedBy", "user-2");
        obj.setUpdatedBy("user-2");
        TestIo.output("updatedBy", obj.getUpdatedBy());
        Assertions.assertEquals("user-2", obj.getUpdatedBy());

        TestIo.input("deletedBy", "user-3");
        obj.setDeletedBy("user-3");
        TestIo.output("deletedBy", obj.getDeletedBy());
        Assertions.assertEquals("user-3", obj.getDeletedBy());

        TestIo.input("deleted", true);
        obj.setDeleted(true);
        TestIo.output("deleted", obj.getDeleted());
        Assertions.assertTrue(obj.getDeleted());

        TestIo.input("createdAt", now);
        obj.setCreatedAt(now);
        TestIo.output("createdAt", obj.getCreatedAt());
        Assertions.assertEquals(now, obj.getCreatedAt());

        TestIo.input("updatedAt", now);
        obj.setUpdatedAt(now);
        TestIo.output("updatedAt", obj.getUpdatedAt());
        Assertions.assertEquals(now, obj.getUpdatedAt());

        TestIo.input("deletedAt", now);
        obj.setDeletedAt(now);
        TestIo.output("deletedAt", obj.getDeletedAt());
        Assertions.assertEquals(now, obj.getDeletedAt());
    }

    @Test
    void defaults_whenNotSet() {
        ToolInfraDataObj obj = new ToolInfraDataObj();

        TestIo.input("defaultCheck", "enabled-null");
        TestIo.output("enabled", obj.getEnabled());
        Assertions.assertNull(obj.getEnabled());

        TestIo.input("defaultCheck", "sortOrder-null");
        TestIo.output("sortOrder", obj.getSortOrder());
        Assertions.assertNull(obj.getSortOrder());

        TestIo.input("defaultCheck", "builtIn-null");
        TestIo.output("builtIn", obj.getBuiltIn());
        Assertions.assertNull(obj.getBuiltIn());

        TestIo.input("defaultCheck", "deleted-null");
        TestIo.output("deleted", obj.getDeleted());
        Assertions.assertNull(obj.getDeleted());
    }
}
