package com.drizzlepal.domains.tool.infrastructure.controller.request;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/** ToolUpdateInfraRequest getter/setter 测试。 */
class ToolUpdateInfraRequestTest {

    @Test
    void getterSetter_roundtrip() {
        ToolUpdateInfraRequest req = new ToolUpdateInfraRequest();

        TestIo.input("name", "新名称");
        req.setName("新名称");
        TestIo.output("name", req.getName());
        Assertions.assertEquals("新名称", req.getName());

        TestIo.input("description", "新描述");
        req.setDescription("新描述");
        TestIo.output("description", req.getDescription());
        Assertions.assertEquals("新描述", req.getDescription());

        TestIo.input("category", "MATH");
        req.setCategory("MATH");
        TestIo.output("category", req.getCategory());
        Assertions.assertEquals("MATH", req.getCategory());

        TestIo.input("icon", "icon.svg");
        req.setIcon("icon.svg");
        TestIo.output("icon", req.getIcon());
        Assertions.assertEquals("icon.svg", req.getIcon());

        TestIo.input("enabled", false);
        req.setEnabled(false);
        TestIo.output("enabled", req.getEnabled());
        Assertions.assertFalse(req.getEnabled());

        TestIo.input("sortOrder", 9);
        req.setSortOrder(9);
        TestIo.output("sortOrder", req.getSortOrder());
        Assertions.assertEquals(Integer.valueOf(9), req.getSortOrder());

        TestIo.input("tagIds", "[tag-1]");
        req.setTagIds(List.of("tag-1"));
        TestIo.output("tagIds", req.getTagIds());
        Assertions.assertEquals(List.of("tag-1"), req.getTagIds());
    }

    @Test
    void defaults_whenNotSet() {
        ToolUpdateInfraRequest req = new ToolUpdateInfraRequest();

        TestIo.input("defaultCheck", "name-null");
        TestIo.output("name", req.getName());
        Assertions.assertNull(req.getName());

        TestIo.input("defaultCheck", "enabled-null");
        TestIo.output("enabled", req.getEnabled());
        Assertions.assertNull(req.getEnabled());
    }
}
