package com.drizzlepal.commons.ai.model;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChatRequestTest {

    @Test
    void defaultConstructorCreatesEmptyRequest() {
        ChatRequest req = new ChatRequest();
        assertNull(req.getProvider());
        assertNull(req.getModel());
        assertNull(req.getMessages());
        assertNull(req.getTemperature());
        assertNull(req.getMaxTokens());
        assertNull(req.getTopP());
        assertNull(req.getStop());
        assertFalse(req.isStream());
        assertNull(req.getReasoningEffort());
        assertNull(req.getEnableThinking());
        assertNull(req.getThinkingBudget());
        assertNull(req.getExtra());
        assertNull(req.getTools());
    }

    @Test
    void settersRoundTrip() {
        ChatRequest req = new ChatRequest();
        req.setProvider("openai");
        req.setModel("gpt-4o");
        req.setTemperature(0.7);
        req.setMaxTokens(1000);
        req.setTopP(0.9);
        req.setStream(true);
        req.setReasoningEffort("high");
        req.setEnableThinking(true);
        req.setThinkingBudget(2000);
        req.setStop(java.util.List.of("###"));
        Map<String, Object> extra = new LinkedHashMap<>();
        extra.put("key", "value");
        req.setExtra(extra);
        req.setTools(java.util.List.of(new ToolDefinition("search", "搜索", null)));

        assertEquals("openai", req.getProvider());
        assertEquals("gpt-4o", req.getModel());
        assertEquals(Double.valueOf(0.7), req.getTemperature());
        assertEquals(Integer.valueOf(1000), req.getMaxTokens());
        assertEquals(Double.valueOf(0.9), req.getTopP());
        assertTrue(req.isStream());
        assertEquals("high", req.getReasoningEffort());
        assertTrue(req.getEnableThinking());
        assertEquals(Integer.valueOf(2000), req.getThinkingBudget());
        assertEquals(java.util.List.of("###"), req.getStop());
        assertEquals(extra, req.getExtra());
        assertEquals(1, req.getTools().size());
    }

    @Test
    void streamDefaultIsFalse() {
        ChatRequest req = new ChatRequest();
        assertFalse(req.isStream());
    }
}
