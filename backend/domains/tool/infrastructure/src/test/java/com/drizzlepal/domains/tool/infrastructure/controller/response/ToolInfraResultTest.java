package com.drizzlepal.domains.tool.infrastructure.controller.response;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** ToolInfraResult 构造与 getter/setter 测试。 */
class ToolInfraResultTest {

    @Test
    void allArgs_and_setters() {
        List<ToolTagInfraResult> tags = List.of(
                new ToolTagInfraResult("tag-1", "标签1", List.of("cat-1"), "#ff0000", "描述"));

        TestIo.input("id", "tool-1");
        ToolInfraResult result = new ToolInfraResult("tool-1", "base64", "Base64 工具", "编码解码", "编码", "icon.png",
                true, 3, true, tags);
        TestIo.output("id", result.getId());
        TestIo.output("code", result.getCode());
        TestIo.output("name", result.getName());
        TestIo.output("description", result.getDescription());
        TestIo.output("category", result.getCategory());
        TestIo.output("icon", result.getIcon());
        TestIo.output("enabled", result.isEnabled());
        TestIo.output("sortOrder", result.getSortOrder());
        TestIo.output("builtIn", result.isBuiltIn());
        TestIo.output("tagsSize", result.getTags().size());

        assertEquals("tool-1", result.getId());
        assertEquals("base64", result.getCode());
        assertEquals("Base64 工具", result.getName());
        assertEquals("编码解码", result.getDescription());
        assertEquals("编码", result.getCategory());
        assertEquals("icon.png", result.getIcon());
        assertTrue(result.isEnabled());
        assertEquals(3, result.getSortOrder());
        assertTrue(result.isBuiltIn());
        assertEquals(tags, result.getTags());

        TestIo.input("newName", "新名称");
        result.setId("tool-2");
        result.setCode("hex");
        result.setName("新名称");
        result.setDescription("新描述");
        result.setCategory("转换");
        result.setIcon("new.png");
        result.setEnabled(false);
        result.setSortOrder(5);
        result.setBuiltIn(false);
        result.setTags(List.of());
        TestIo.output("newName", result.getName());
        TestIo.output("newEnabled", result.isEnabled());
        TestIo.output("newBuiltIn", result.isBuiltIn());

        assertEquals("tool-2", result.getId());
        assertEquals("hex", result.getCode());
        assertEquals("新名称", result.getName());
        assertEquals("新描述", result.getDescription());
        assertEquals("转换", result.getCategory());
        assertEquals("new.png", result.getIcon());
        assertFalse(result.isEnabled());
        assertEquals(5, result.getSortOrder());
        assertFalse(result.isBuiltIn());
        assertTrue(result.getTags().isEmpty());
    }

    @Test
    void defaultConstructor() {
        TestIo.input("call", "defaultConstructor");
        ToolInfraResult result = new ToolInfraResult();
        TestIo.output("idNull", result.getId() == null);
        TestIo.output("tagsNull", result.getTags() == null);
        assertNull(result.getId());
        assertNull(result.getCode());
        assertFalse(result.isEnabled());
        assertEquals(0, result.getSortOrder());
        assertNull(result.getTags());
    }

}
