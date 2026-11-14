package com.drizzlepal.commons.ai.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ToolDefinitionTest {

    @Test
    void defaultConstructorCreatesEmptyDefinition() {
        ToolDefinition def = new ToolDefinition();
        assertNull(def.getName());
        assertNull(def.getDescription());
        assertNull(def.getParameters());
    }

    @Test
    void allArgsConstructorSetsFields() {
        ToolParameter params = new ToolParameter("object", "参数");
        ToolDefinition def = new ToolDefinition("getWeather", "查询天气", params);
        assertEquals("getWeather", def.getName());
        assertEquals("查询天气", def.getDescription());
        assertEquals(params, def.getParameters());
    }

    @Test
    void noArgsFactoryCreatesObjectParameter() {
        ToolDefinition def = ToolDefinition.noArgs("hello", "打招呼");
        assertEquals("hello", def.getName());
        assertEquals("打招呼", def.getDescription());
        assertNotNull(def.getParameters());
        assertEquals("object", def.getParameters().getType());
    }

    @Test
    void settersRoundTrip() {
        ToolDefinition def = new ToolDefinition();
        def.setName("search");
        def.setDescription("搜索");
        def.setParameters(new ToolParameter("string", "关键词"));
        assertEquals("search", def.getName());
        assertEquals("搜索", def.getDescription());
        assertEquals("string", def.getParameters().getType());
    }
}
