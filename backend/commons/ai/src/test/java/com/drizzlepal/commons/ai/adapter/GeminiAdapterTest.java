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

class GeminiAdapterTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final GeminiAdapter adapter = new GeminiAdapter(objectMapper);

    @Test
    void supportsGoogleType() {
        TestIo.input("providerType", "google");
        boolean result = adapter.supports("google");
        TestIo.output("supports", result);
        assertEquals(true, result);
    }

    @Test
    void buildUrlForGenerateContent() {
        TestIo.input("baseUrl", "https://generativelanguage.googleapis.com");
        String url = adapter.buildUrl("https://generativelanguage.googleapis.com", "gemini-pro");
        TestIo.output("url", url);
        assertEquals("https://generativelanguage.googleapis.com/v1beta/models/gemini-pro:generateContent", url);
    }

    @Test
    void buildHeadersNoAuth() {
        TestIo.input("apiKey", "test-key");
        Map<String, String> headers = adapter.buildHeaders("test-key");
        TestIo.output("headers", headers);
        assertEquals("application/json", headers.get("Content-Type"));
    }

    @Test
    void buildRequestBodyWithContents() {
        ChatRequest request = new ChatRequest();
        request.setModel("gemini-pro");
        request.setMessages(List.of(new ChatMessage(ChatRole.USER, "hello")));
        request.setTemperature(0.5);
        TestIo.input("messages", "user");

        Map<String, Object> body = adapter.buildRequestBody(request);
        TestIo.output("hasContents", body.containsKey("contents"));
        TestIo.output("hasGenConfig", body.containsKey("generationConfig"));

        assertNotNull(body.get("contents"));
        assertNotNull(body.get("generationConfig"));
    }

    @Test
    void parseResponseExtractsText() {
        Map<String, Object> raw = Map.of("candidates",
                List.of(Map.of("content", Map.of("parts", List.of(Map.of("text", "Hi there!"))), "finishReason",
                        "STOP")),
                "usageMetadata", Map.of("promptTokenCount", 5, "candidatesTokenCount", 3, "totalTokenCount", 8));
        TestIo.input("rawModel", "gemini-pro");

        ChatResponse resp = adapter.parseResponse(raw, "gemini-pro");
        TestIo.output("content", resp.getContent());
        TestIo.output("finishReason", resp.getFinishReason());

        assertEquals("Hi there!", resp.getContent());
        assertEquals("STOP", resp.getFinishReason());
        assertNotNull(resp.getUsage());
        assertEquals(8, resp.getUsage().getTotalTokens());
    }

    @Test
    void parseChunkWithText() {
        String sseData = "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"Hello\"}]}}]}";
        TestIo.input("sseData", sseData);

        var chunk = adapter.parseChunk(sseData, "gemini-pro");
        TestIo.output("delta", chunk != null ? chunk.getDelta() : null);

        assertNotNull(chunk);
        assertEquals("Hello", chunk.getDelta());
    }

    @Test
    void parseChunkWithFinishReason() {
        String sseData = "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"\"}]},\"finishReason\":\"STOP\"}]}";
        TestIo.input("sseData", sseData);

        var chunk = adapter.parseChunk(sseData, "gemini-pro");
        TestIo.output("done", chunk != null ? chunk.isDone() : null);

        assertNotNull(chunk);
        assertEquals(true, chunk.isDone());
        assertEquals("STOP", chunk.getFinishReason());
    }
}
