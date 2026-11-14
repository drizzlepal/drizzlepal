package com.drizzlepal.commons.ai.model;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ToolParameterTest {

    @Test
    void defaultConstructorCreatesEmptyParameter() {
        ToolParameter param = new ToolParameter();
        assertNull(param.getType());
        assertNull(param.getDescription());
        assertNull(param.getEnumValues());
        assertNull(param.getProperties());
        assertNull(param.getRequired());
        assertNull(param.getItems());
    }

    @Test
    void typeDescriptionConstructorSetsFields() {
        ToolParameter param = new ToolParameter("string", "用户名称");
        assertEquals("string", param.getType());
        assertEquals("用户名称", param.getDescription());
    }

    @Test
    void objectFactoryCreatesObjectParameter() {
        Map<String, ToolParameter> props = new LinkedHashMap<>();
        props.put("name", new ToolParameter("string", "姓名"));
        ToolParameter param = ToolParameter.object("用户对象", props, new String[] { "name" });
        assertEquals("object", param.getType());
        assertEquals("用户对象", param.getDescription());
        assertEquals(props, param.getProperties());
        assertArrayEquals(new String[] { "name" }, param.getRequired());
    }

    @Test
    void arrayFactoryCreatesArrayParameter() {
        ToolParameter items = new ToolParameter("string", "数组元素");
        ToolParameter param = ToolParameter.array("标签列表", items);
        assertEquals("array", param.getType());
        assertEquals("标签列表", param.getDescription());
        assertEquals(items, param.getItems());
    }

    @Test
    void settersRoundTrip() {
        ToolParameter param = new ToolParameter();
        param.setType("integer");
        param.setDescription("年龄");
        param.setEnumValues(new Object[] { 1, 2, 3 });
        param.setRequired(new String[] { "age" });
        param.setItems(new ToolParameter("string", "元素"));

        assertEquals("integer", param.getType());
        assertEquals("年龄", param.getDescription());
        assertArrayEquals(new Object[] { 1, 2, 3 }, param.getEnumValues());
        assertArrayEquals(new String[] { "age" }, param.getRequired());
        assertEquals("string", param.getItems().getType());
    }
}
