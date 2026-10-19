package com.drizzlepal.commons.ai.adapter;

import java.util.List;
import java.util.Map;

import com.drizzlepal.commons.ai.model.ChatMessage;
import com.drizzlepal.commons.ai.model.ChatRequest;
import com.drizzlepal.commons.ai.model.ChatResponse;
import com.drizzlepal.commons.ai.model.ChatRole;
import com.drizzlepal.commons.test.TestIo;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class AnthropicAdapterTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final AnthropicAdapter adapter = new AnthropicAdapter(objectMapper);

    @Test
    void supportsAnthropicType() {
        TestIo.input("providerType", "anthropic");
        boolean result = adapter.supports("anthropic");
        TestIo.output("supports", result);
        assertEquals(true, result);
    }

    @Test
    void buildUrlForMessages() {
        TestIo.input("baseUrl", "https://api.anthropic.com");
        String url = adapter.buildUrl("https://api.anthropic.com", "claude-sonnet-4-20250514");
        TestIo.output("url", url);
        assertEquals("https://api.anthropic.com/v1/messages", url);
    }

    @Test
    void buildHeadersWithApiKeyAndVersion() {
        TestIo.input("apiKey", "sk-ant-test");
        Map<String, String> headers = adapter.buildHeaders("sk-ant-test");
        TestIo.output("headers", headers);
        assertEquals("sk-ant-test", headers.get("x-api-key"));
        assertEquals("2023-06-01", headers.get("anthropic-version"));
    }

    @Test
    void buildRequestBodySeparatesSystemPrompt() {
        ChatRequest request = new ChatRequest();
        request.setModel("claude-sonnet-4-20250514");
        request.setMessages(
                List.of(new ChatMessage(ChatRole.SYSTEM, "You are helpful"), new ChatMessage(ChatRole.USER, "hello")));
        request.setMaxTokens(200);
        TestIo.input("messages", "system+user");

        Map<String, Object> body = adapter.buildRequestBody(request);
        TestIo.output("hasSystem", body.containsKey("system"));
        TestIo.output("messagesSize", ((List<?>) body.get("messages")).size());

        assertEquals("You are helpful", body.get("system"));
        assertEquals(1, ((List<?>) body.get("messages")).size());
        assertEquals(200, body.get("max_tokens"));
    }

    @Test
    void parseResponseExtractsTextContent() {
        Map<String, Object> raw = Map.of("id", "msg-123", "model", "claude-sonnet-4-20250514", "content",
                List.of(Map.of("type", "text", "text", "Hello!")), "stop_reason", "end_turn", "usage",
                Map.of("input_tokens", 10, "output_tokens", 5));
        TestIo.input("rawId", "msg-123");

        ChatResponse resp = adapter.parseResponse(raw, "claude-sonnet-4-20250514");
        TestIo.output("content", resp.getContent());
        TestIo.output("finishReason", resp.getFinishReason());

        assertEquals("msg-123", resp.getId());
        assertEquals("Hello!", resp.getContent());
        assertEquals("end_turn", resp.getFinishReason());
        assertNotNull(resp.getUsage());
    }

    @Test
    void parseChunkContentBlockDelta() {
        String sseData = "{\"type\":\"content_block_delta\",\"delta\":{\"type\":\"text_delta\",\"text\":\"Hi\"}}";
        TestIo.input("sseData", sseData);

        var chunk = adapter.parseChunk(sseData, "claude-sonnet-4-20250514");
        TestIo.output("delta", chunk != null ? chunk.getDelta() : null);

        assertNotNull(chunk);
        assertEquals("Hi", chunk.getDelta());
    }

    @Test
    void parseChunkMessageDeltaWithStopReason() {
        String sseData = "{\"type\":\"message_delta\",\"delta\":{\"stop_reason\":\"end_turn\"},\"usage\":{\"output_tokens\":10}}";
        TestIo.input("sseData", sseData);

        var chunk = adapter.parseChunk(sseData, "claude-sonnet-4-20250514");
        TestIo.output("done", chunk != null ? chunk.isDone() : null);
        TestIo.output("finishReason", chunk != null ? chunk.getFinishReason() : null);

        assertNotNull(chunk);
        assertEquals(true, chunk.isDone());
        assertEquals("end_turn", chunk.getFinishReason());
    }
}
