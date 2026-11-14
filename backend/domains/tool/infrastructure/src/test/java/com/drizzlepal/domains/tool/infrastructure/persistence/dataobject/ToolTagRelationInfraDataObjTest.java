package com.drizzlepal.domains.tool.infrastructure.persistence.dataobject;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/** 工具-标签关联数据对象 getter/setter 测试。 */
class ToolTagRelationInfraDataObjTest {

    @Test
    void getterSetter_roundtrip() {
        ToolTagRelationInfraDataObj relation = new ToolTagRelationInfraDataObj();
        LocalDateTime now = LocalDateTime.of(2026, 11, 13, 10, 30);

        TestIo.input("id", "rel-1");
        relation.setId("rel-1");
        TestIo.output("id", relation.getId());
        Assertions.assertEquals("rel-1", relation.getId());

        TestIo.input("toolId", "tool-1");
        relation.setToolId("tool-1");
        TestIo.output("toolId", relation.getToolId());
        Assertions.assertEquals("tool-1", relation.getToolId());

        TestIo.input("tagId", "tag-1");
        relation.setTagId("tag-1");
        TestIo.output("tagId", relation.getTagId());
        Assertions.assertEquals("tag-1", relation.getTagId());

        TestIo.input("createdAt", now);
        relation.setCreatedAt(now);
        TestIo.output("createdAt", relation.getCreatedAt());
        Assertions.assertEquals(now, relation.getCreatedAt());
    }

    @Test
    void defaults_whenNotSet() {
        ToolTagRelationInfraDataObj relation = new ToolTagRelationInfraDataObj();

        TestIo.input("defaultCheck", "toolId-null");
        TestIo.output("toolId", relation.getToolId());
        Assertions.assertNull(relation.getToolId());

        TestIo.input("defaultCheck", "tagId-null");
        TestIo.output("tagId", relation.getTagId());
        Assertions.assertNull(relation.getTagId());

        TestIo.input("defaultCheck", "createdAt-null");
        TestIo.output("createdAt", relation.getCreatedAt());
        Assertions.assertNull(relation.getCreatedAt());
    }
}
