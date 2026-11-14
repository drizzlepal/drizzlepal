package com.drizzlepal.commons.ai.model;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ModelInfoTest {

    @Test
    void defaultConstructorShouldCreateEmptyModelInfo() {
        ModelInfo info = new ModelInfo();
        TestIo.output("provider", info.getProvider());
        TestIo.output("id", info.getId());
        assertNull(info.getProvider());
        assertNull(info.getId());
    }

    @Test
    void providerIdConstructorShouldSetFields() {
        ModelInfo info = new ModelInfo("openai", "gpt-4");
        TestIo.input("provider", "openai");
        TestIo.input("id", "gpt-4");
        TestIo.output("provider", info.getProvider());
        TestIo.output("id", info.getId());
        assertEquals("openai", info.getProvider());
        assertEquals("gpt-4", info.getId());
    }

    @Test
    void hasCapabilityShouldReturnTrueWhenContains() {
        ModelInfo info = new ModelInfo("openai", "gpt-4");
        info.setCapabilities(List.of("tool_call", "reasoning", "vision"));
        TestIo.output("hasToolCall", info.hasCapability("tool_call"));
        TestIo.output("hasVision", info.hasCapability("vision"));
        assertTrue(info.hasCapability("tool_call"));
        assertTrue(info.hasCapability("vision"));
        assertFalse(info.hasCapability("audio"));
    }

    @Test
    void supportsReasoningShouldReturnTrueWhenHasReasoningCapability() {
        ModelInfo info = new ModelInfo("openai", "gpt-4");
        info.setCapabilities(List.of("reasoning"));
        TestIo.output("supportsReasoning", info.supportsReasoning());
        assertTrue(info.supportsReasoning());
    }

    @Test
    void supportsVisionShouldReturnTrueWhenHasVisionOrImage() {
        ModelInfo info = new ModelInfo("openai", "gpt-4");
        info.setCapabilities(List.of("image"));
        assertTrue(info.supportsVision());

        info.setCapabilities(List.of("vision"));
        assertTrue(info.supportsVision());

        info.setCapabilities(List.of("tool_call"));
        assertFalse(info.supportsVision());
    }

    @Test
    void supportsToolCallShouldReturnTrueWhenHasToolCallCapability() {
        ModelInfo info = new ModelInfo("openai", "gpt-4");
        info.setCapabilities(List.of("tool_call"));
        TestIo.output("supportsToolCall", info.supportsToolCall());
        assertTrue(info.supportsToolCall());
    }

    @Test
    void settersShouldWork() {
        ModelInfo info = new ModelInfo();
        info.setProvider("anthropic");
        info.setId("claude-3");
        info.setDisplayName("Claude 3");
        info.setContextWindow(200000);
        info.setMaxOutputTokens(4096);
        info.setKnowledgeCutoff("2024-04");
        info.setOwnedBy("anthropic");
        TestIo.output("provider", info.getProvider());
        TestIo.output("id", info.getId());
        TestIo.output("displayName", info.getDisplayName());
        TestIo.output("contextWindow", info.getContextWindow());
        TestIo.output("maxOutputTokens", info.getMaxOutputTokens());
        TestIo.output("knowledgeCutoff", info.getKnowledgeCutoff());
        TestIo.output("ownedBy", info.getOwnedBy());
        assertEquals("anthropic", info.getProvider());
        assertEquals("claude-3", info.getId());
        assertEquals("Claude 3", info.getDisplayName());
        assertEquals(Integer.valueOf(200000), info.getContextWindow());
        assertEquals(Integer.valueOf(4096), info.getMaxOutputTokens());
        assertEquals("2024-04", info.getKnowledgeCutoff());
        assertEquals("anthropic", info.getOwnedBy());
    }

    @Test
    void hasCapabilityReturnsFalseWhenCapabilitiesNull() {
        ModelInfo info = new ModelInfo("openai", "gpt-4");
        TestIo.output("hasCapability", info.hasCapability("tool_call"));
        assertFalse(info.hasCapability("tool_call"));
        assertFalse(info.supportsReasoning());
        assertFalse(info.supportsVision());
        assertFalse(info.supportsToolCall());
    }

}
