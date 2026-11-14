package com.drizzlepal.commons.ai.model;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChatResponseTest {

    @Test
    void defaultConstructorCreatesEmptyResponse() {
        ChatResponse resp = new ChatResponse();
        assertNull(resp.getId());
        assertNull(resp.getModel());
        assertNull(resp.getContent());
        assertNull(resp.getReasoningContent());
        assertNull(resp.getFinishReason());
        assertNull(resp.getUsage());
        assertNull(resp.getRaw());
        assertNull(resp.getToolCalls());
        assertFalse(resp.hasToolCalls());
    }

    @Test
    void settersRoundTrip() {
        ChatResponse resp = new ChatResponse();
        resp.setId("cmpl-1");
        resp.setModel("gpt-4o");
        resp.setContent("hello");
        resp.setReasoningContent("thinking");
        resp.setFinishReason("stop");
        ChatResponse.Usage usage = new ChatResponse.Usage();
        usage.setPromptTokens(10);
        usage.setCompletionTokens(5);
        usage.setTotalTokens(15);
        resp.setUsage(usage);
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("provider", "openai");
        resp.setRaw(raw);
        resp.setToolCalls(java.util.List.of(new ToolCallRequest("call-1", "search", "{}")));

        assertEquals("cmpl-1", resp.getId());
        assertEquals("gpt-4o", resp.getModel());
        assertEquals("hello", resp.getContent());
        assertEquals("thinking", resp.getReasoningContent());
        assertEquals("stop", resp.getFinishReason());
        assertEquals(usage, resp.getUsage());
        assertEquals(raw, resp.getRaw());
        assertEquals(1, resp.getToolCalls().size());
        assertTrue(resp.hasToolCalls());
    }

    @Test
    void hasToolCallsReturnsFalseWhenNull() {
        ChatResponse resp = new ChatResponse();
        assertFalse(resp.hasToolCalls());
    }

    @Test
    void usageRoundTrip() {
        ChatResponse.Usage usage = new ChatResponse.Usage();
        usage.setPromptTokens(100);
        usage.setCompletionTokens(50);
        usage.setTotalTokens(150);
        assertEquals(100, usage.getPromptTokens());
        assertEquals(50, usage.getCompletionTokens());
        assertEquals(150, usage.getTotalTokens());
    }
}
