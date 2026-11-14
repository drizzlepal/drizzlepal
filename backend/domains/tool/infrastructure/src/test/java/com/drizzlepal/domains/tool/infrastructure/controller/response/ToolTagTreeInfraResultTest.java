package com.drizzlepal.domains.tool.infrastructure.controller.response;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/** ToolTagTreeInfraResult 构造与 getter/setter 测试。 */
class ToolTagTreeInfraResultTest {

    @Test
    void allArgs_and_setters() {
        List<ToolTagTreeInfraResult> children = List.of();
        List<ToolTagInfraResult> tags = List.of(new ToolTagInfraResult("tag-1", "标签1", List.of("cat-1"), "#ff0000",
                "描述"));

        TestIo.input("id", "cat-1");
        ToolTagTreeInfraResult res = new ToolTagTreeInfraResult("cat-1", "工具类", null, 1, "工具类别", children, tags);
        TestIo.output("id", res.getId());
        TestIo.output("name", res.getName());
        TestIo.output("parentId", res.getParentId());
        TestIo.output("sort", res.getSort());
        TestIo.output("description", res.getDescription());
        TestIo.output("childrenSize", res.getChildren().size());
        TestIo.output("tagsSize", res.getTags().size());

        Assertions.assertEquals("cat-1", res.getId());
        Assertions.assertEquals("工具类", res.getName());
        Assertions.assertNull(res.getParentId());
        Assertions.assertEquals(1, res.getSort());
        Assertions.assertEquals("工具类别", res.getDescription());
        Assertions.assertEquals(0, res.getChildren().size());
        Assertions.assertEquals(1, res.getTags().size());

        TestIo.input("newName", "新类别");
        res.setName("新类别");
        TestIo.output("name", res.getName());
        Assertions.assertEquals("新类别", res.getName());

        TestIo.input("newSort", 5);
        res.setSort(5);
        TestIo.output("sort", res.getSort());
        Assertions.assertEquals(5, res.getSort());
    }

    @Test
    void defaultConstructor() {
        TestIo.input("call", "defaultConstructor");
        ToolTagTreeInfraResult res = new ToolTagTreeInfraResult();
        TestIo.output("idNull", res.getId() == null);
        TestIo.output("sort", res.getSort());
        Assertions.assertNull(res.getId());
        Assertions.assertEquals(0, res.getSort());
    }
}
