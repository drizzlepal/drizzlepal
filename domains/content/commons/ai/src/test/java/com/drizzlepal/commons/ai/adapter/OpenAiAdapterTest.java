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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenAiAdapterTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final OpenAiAdapter adapter = new OpenAiAdapter(objectMapper);

    @Test
    void supportsOpenAiType() {
        TestIo.input("providerType", "openai");
        boolean result = adapter.supports("openai");
        TestIo.output("supports", result);
        assertTrue(result);
    }

    @Test
    void doesNotSupportOtherTypes() {
        TestIo.input("providerType", "anthropic");
        boolean result = adapter.supports("anthropic");
        TestIo.output("supports", result);
        assertEquals(false, result);
    }

    @Test
    void buildUrlForChatCompletions() {
        TestIo.input("baseUrl", "https://api.openai.com/v1");
        String url = adapter.buildUrl("https://api.openai.com/v1", "gpt-4o");
        TestIo.output("url", url);
        assertEquals("https://api.openai.com/v1/chat/completions", url);
    }

    @Test
    void buildHeadersWithBearerToken() {
        TestIo.input("apiKey", "sk-test");
        Map<String, String> headers = adapter.buildHeaders("sk-test");
        TestIo.output("headers", headers);
        assertEquals("Bearer sk-test", headers.get("Authorization"));
    }

    @Test
    void buildRequestBodyWithAllParams() {
        ChatRequest request = new ChatRequest();
        request.setModel("gpt-4o");
        request.setMessages(List.of(new ChatMessage(ChatRole.USER, "hello")));
        request.setTemperature(0.7);
        request.setMaxTokens(100);
        TestIo.input("request", "model=gpt-4o, temp=0.7, maxTokens=100");

        Map<String, Object> body = adapter.buildRequestBody(request);
        TestIo.output("body", body);

        assertEquals("gpt-4o", body.get("model"));
        assertEquals(false, body.get("stream"));
        assertEquals(0.7, body.get("temperature"));
        assertEquals(100, body.get("max_tokens"));
    }

    @Test
    void parseResponseExtractsContent() {
        Map<String, Object> raw = Map.of("id", "chatcmpl-123", "model", "gpt-4o", "choices",
                List.of(Map.of("message", Map.of("content", "你好！"), "finish_reason", "stop")), "usage",
                Map.of("prompt_tokens", 10, "completion_tokens", 5, "total_tokens", 15));
        TestIo.input("rawId", "chatcmpl-123");

        ChatResponse resp = adapter.parseResponse(raw, "gpt-4o");
        TestIo.output("content", resp.getContent());
        TestIo.output("finishReason", resp.getFinishReason());

        assertEquals("chatcmpl-123", resp.getId());
        assertEquals("你好！", resp.getContent());
        assertEquals("stop", resp.getFinishReason());
        assertNotNull(resp.getUsage());
        assertEquals(15, resp.getUsage().getTotalTokens());
    }

    @Test
    void parseChunkReturnsChunkForData() {
        String sseData = "{\"id\":\"chatcmpl-123\",\"choices\":[{\"delta\":{\"content\":\"Hi\"},\"finish_reason\":null}]}";
        TestIo.input("sseData", sseData);

        var chunk = adapter.parseChunk(sseData, "gpt-4o");
        TestIo.output("delta", chunk != null ? chunk.getDelta() : null);

        assertNotNull(chunk);
        assertEquals("Hi", chunk.getDelta());
        assertEquals(false, chunk.isDone());
    }

    @Test
    void parseChunkReturnsNullForDone() {
        TestIo.input("sseData", "[DONE]");
        var chunk = adapter.parseChunk("[DONE]", "gpt-4o");
        TestIo.output("chunk", chunk);
        assertNull(chunk);
    }

    @Test
    void parseChunkDetectsFinishReason() {
        String sseData = "{\"id\":\"chatcmpl-123\",\"choices\":[{\"delta\":{},\"finish_reason\":\"stop\"}]}";
        TestIo.input("sseData", sseData);

        var chunk = adapter.parseChunk(sseData, "gpt-4o");
        TestIo.output("done", chunk != null ? chunk.isDone() : null);

        assertNotNull(chunk);
        assertEquals(true, chunk.isDone());
        assertEquals("stop", chunk.getFinishReason());
    }
}
