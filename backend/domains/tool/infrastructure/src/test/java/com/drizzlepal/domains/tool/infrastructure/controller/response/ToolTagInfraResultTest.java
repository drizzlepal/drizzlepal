package com.drizzlepal.domains.tool.infrastructure.controller.response;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/** ToolTagInfraResult 构造与 getter/setter 测试。 */
class ToolTagInfraResultTest {

    @Test
    void allArgs_and_setters() {
        List<String> categoryIds = List.of("cat-1");

        TestIo.input("id", "tag-1");
        ToolTagInfraResult res = new ToolTagInfraResult("tag-1", "标签1", categoryIds, "#ff0000", "描述");
        TestIo.output("id", res.getId());
        TestIo.output("name", res.getName());
        TestIo.output("categoryIds", res.getCategoryIds());
        TestIo.output("color", res.getColor());
        TestIo.output("description", res.getDescription());

        Assertions.assertEquals("tag-1", res.getId());
        Assertions.assertEquals("标签1", res.getName());
        Assertions.assertEquals(categoryIds, res.getCategoryIds());
        Assertions.assertEquals("#ff0000", res.getColor());
        Assertions.assertEquals("描述", res.getDescription());

        TestIo.input("newName", "标签2");
        res.setName("标签2");
        TestIo.output("name", res.getName());
        Assertions.assertEquals("标签2", res.getName());

        TestIo.input("newColor", "#00ff00");
        res.setColor("#00ff00");
        TestIo.output("color", res.getColor());
        Assertions.assertEquals("#00ff00", res.getColor());
    }

    @Test
    void defaultConstructor() {
        TestIo.input("call", "defaultConstructor");
        ToolTagInfraResult res = new ToolTagInfraResult();
        TestIo.output("idNull", res.getId() == null);
        TestIo.output("categoryIdsNull", res.getCategoryIds() == null);
        Assertions.assertNull(res.getId());
        Assertions.assertNull(res.getCategoryIds());
    }
}
