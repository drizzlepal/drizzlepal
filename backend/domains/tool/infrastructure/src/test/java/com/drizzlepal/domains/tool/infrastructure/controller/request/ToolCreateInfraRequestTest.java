package com.drizzlepal.domains.tool.infrastructure.controller.request;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/** ToolCreateInfraRequest 构造与 getter/setter 测试。 */
class ToolCreateInfraRequestTest {

    @Test
    void getterSetter_roundtrip() {
        ToolCreateInfraRequest req = new ToolCreateInfraRequest();

        TestIo.input("code", "id-photo");
        req.setCode("id-photo");
        TestIo.output("code", req.getCode());
        Assertions.assertEquals("id-photo", req.getCode());

        TestIo.input("name", "证件照");
        req.setName("证件照");
        TestIo.output("name", req.getName());
        Assertions.assertEquals("证件照", req.getName());

        TestIo.input("description", "描述");
        req.setDescription("描述");
        TestIo.output("description", req.getDescription());
        Assertions.assertEquals("描述", req.getDescription());

        TestIo.input("category", "IMAGE");
        req.setCategory("IMAGE");
        TestIo.output("category", req.getCategory());
        Assertions.assertEquals("IMAGE", req.getCategory());

        TestIo.input("icon", "icon.svg");
        req.setIcon("icon.svg");
        TestIo.output("icon", req.getIcon());
        Assertions.assertEquals("icon.svg", req.getIcon());

        TestIo.input("enabled", true);
        req.setEnabled(true);
        TestIo.output("enabled", req.getEnabled());
        Assertions.assertTrue(req.getEnabled());

        TestIo.input("sortOrder", 2);
        req.setSortOrder(2);
        TestIo.output("sortOrder", req.getSortOrder());
        Assertions.assertEquals(Integer.valueOf(2), req.getSortOrder());

        TestIo.input("tagIds", "[tag-1]");
        req.setTagIds(List.of("tag-1"));
        TestIo.output("tagIds", req.getTagIds());
        Assertions.assertEquals(List.of("tag-1"), req.getTagIds());
    }

    @Test
    void defaults_whenNotSet() {
        ToolCreateInfraRequest req = new ToolCreateInfraRequest();

        TestIo.input("defaultCheck", "code-null");
        TestIo.output("code", req.getCode());
        Assertions.assertNull(req.getCode());

        TestIo.input("defaultCheck", "enabled-null");
        TestIo.output("enabled", req.getEnabled());
        Assertions.assertNull(req.getEnabled());
    }
}
