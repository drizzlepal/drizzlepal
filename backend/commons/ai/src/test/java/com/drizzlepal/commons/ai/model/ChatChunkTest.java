package com.drizzlepal.commons.ai.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChatChunkTest {

    @Test
    void defaultConstructorCreatesEmptyChunk() {
        ChatChunk chunk = new ChatChunk();
        assertNull(chunk.getId());
        assertNull(chunk.getModel());
        assertNull(chunk.getDelta());
        assertNull(chunk.getReasoningDelta());
        assertNull(chunk.getFinishReason());
        assertNull(chunk.getUsage());
        assertFalse(chunk.isDone());
    }

    @Test
    void settersRoundTrip() {
        ChatChunk chunk = new ChatChunk();
        chunk.setId("cmpl-1");
        chunk.setModel("gpt-4o");
        chunk.setDelta("hello");
        chunk.setReasoningDelta("thinking");
        chunk.setFinishReason("stop");
        ChatResponse.Usage usage = new ChatResponse.Usage();
        usage.setPromptTokens(10);
        chunk.setUsage(usage);
        chunk.setDone(true);

        assertEquals("cmpl-1", chunk.getId());
        assertEquals("gpt-4o", chunk.getModel());
        assertEquals("hello", chunk.getDelta());
        assertEquals("thinking", chunk.getReasoningDelta());
        assertEquals("stop", chunk.getFinishReason());
        assertEquals(usage, chunk.getUsage());
        assertTrue(chunk.isDone());
    }

    @Test
    void doneFlagRoundTrip() {
        ChatChunk chunk = new ChatChunk();
        chunk.setDone(false);
        assertFalse(chunk.isDone());
        chunk.setDone(true);
        assertTrue(chunk.isDone());
    }
}
