package com.drizzlepal.commons.ai.adapter;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.drizzlepal.commons.ai.model.ChatMessage;
import com.drizzlepal.commons.ai.model.ChatRequest;
import com.drizzlepal.commons.ai.model.ChatResponse;
import com.drizzlepal.commons.ai.model.ChatRole;
import com.drizzlepal.commons.ai.model.ChatChunk;
import com.drizzlepal.commons.ai.model.ModelInfo;
import com.drizzlepal.commons.ai.model.ToolCallRequest;
import com.drizzlepal.commons.ai.model.ToolDefinition;
import com.drizzlepal.commons.ai.model.ToolParameter;
import com.drizzlepal.commons.test.TestIo;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GeminiAdapterTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final GeminiAdapter adapter = new GeminiAdapter(objectMapper);

    @Test
    void supportsGoogleType() {
        TestIo.input("providerType", "google");
        assertTrue(adapter.supports("google"));
    }

    @Test
    void doesNotSupportOtherTypes() {
        assertFalse(adapter.supports("openai"));
        assertFalse(adapter.supports("anthropic"));
    }

    @Test
    void buildUrlStripsTrailingSlash() {
        assertEquals("https://api.example.com/v1beta/models/gemini-pro:generateContent",
                adapter.buildUrl("https://api.example.com/", "gemini-pro"));
    }

    @Test
    void buildHeaders() {
        Map<String, String> headers = adapter.buildHeaders("sk-test");
        assertEquals("application/json", headers.get("Content-Type"));
    }

    @Test
    void buildRequestBodyWithSystemAndUser() {
        ChatRequest request = new ChatRequest();
        request.setModel("gemini-pro");
        request.setMessages(List.of(
                new ChatMessage(ChatRole.SYSTEM, "你是助手"),
                new ChatMessage(ChatRole.USER, "你好")));
        request.setTemperature(0.5);
        request.setMaxTokens(500);

        Map<String, Object> body = adapter.buildRequestBody(request);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> contents = (List<Map<String, Object>>) body.get("contents");
        assertEquals(1, contents.size());
        assertEquals("user", contents.get(0).get("role"));
        @SuppressWarnings("unchecked")
        Map<String, Object> systemInstruction = (Map<String, Object>) body.get("systemInstruction");
        assertNotNull(systemInstruction);
    }

    @Test
    void buildRequestBodyWithThinking() {
        ChatRequest request = new ChatRequest();
        request.setModel("gemini-pro");
        request.setMessages(List.of(new ChatMessage(ChatRole.USER, "思考")));
        request.setEnableThinking(true);
        request.setThinkingBudget(1000);

        Map<String, Object> body = adapter.buildRequestBody(request);
        @SuppressWarnings("unchecked")
        Map<String, Object> genConfig = (Map<String, Object>) body.get("generationConfig");
        assertNotNull(genConfig);
        @SuppressWarnings("unchecked")
        Map<String, Object> thinkingConfig = (Map<String, Object>) genConfig.get("thinkingConfig");
        assertEquals(true, thinkingConfig.get("thinkingEnabled"));
        assertEquals(1000, thinkingConfig.get("thinkingBudget"));
    }

    @Test
    void parseResponseWithCandidates() {
        Map<String, Object> raw = new LinkedHashMap<>();
        List<Map<String, Object>> candidates = new java.util.ArrayList<>();
        Map<String, Object> candidate = new LinkedHashMap<>();
        candidate.put("finishReason", "STOP");
        Map<String, Object> content = new LinkedHashMap<>();
        List<Map<String, Object>> parts = new java.util.ArrayList<>();
        Map<String, Object> textPart = new LinkedHashMap<>();
        textPart.put("text", "你好");
        parts.add(textPart);
        content.put("parts", parts);
        candidate.put("content", content);
        candidates.add(candidate);
        raw.put("candidates", candidates);
        raw.put("usageMetadata", Map.of("promptTokenCount", 10, "candidatesTokenCount", 5, "totalTokenCount", 15));

        ChatResponse resp = adapter.parseResponse(raw, "gemini-pro");
        assertEquals("gemini-pro", resp.getModel());
        assertEquals("你好", resp.getContent());
        assertEquals("STOP", resp.getFinishReason());
        assertNotNull(resp.getUsage());
        assertEquals(15, resp.getUsage().getTotalTokens());
    }

    @Test
    void parseChunkText() {
        String sseData = "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"Hi\"}]}}]}";
        ChatChunk chunk = adapter.parseChunk(sseData, "gemini-pro");
        assertNotNull(chunk);
        assertEquals("Hi", chunk.getDelta());
    }

    @Test
    void parseChunkWithFinishReasonDone() {
        String sseData = "{\"candidates\":[{\"finishReason\":\"STOP\"}]}";
        ChatChunk chunk = adapter.parseChunk(sseData, "gemini-pro");
        assertNotNull(chunk);
        assertEquals("STOP", chunk.getFinishReason());
        assertTrue(chunk.isDone());
    }

    @Test
    void parseChunkExceptionReturnsNull() {
        ChatChunk chunk = adapter.parseChunk("invalid-json", "gemini-pro");
        assertNull(chunk);
    }

    @Test
    void listModelsReturnsEmptyOnFailure() {
        List<ModelInfo> models = adapter.listModels("http://invalid", "key");
        assertTrue(models.isEmpty());
    }

    @Test
    void buildRequestBodyAllNullsNoGenConfig() {
        ChatRequest request = new ChatRequest();
        request.setModel("gemini-pro");
        request.setMessages(List.of(new ChatMessage(ChatRole.USER, "hi")));

        Map<String, Object> body = adapter.buildRequestBody(request);
        assertNull(body.get("generationConfig"));
        assertNull(body.get("tools"));
        assertNull(body.get("systemInstruction"));
        assertNotNull(body.get("contents"));
    }

    @Test
    void buildRequestBodyEnableThinkingNull() {
        ChatRequest request = new ChatRequest();
        request.setModel("gemini-pro");
        request.setMessages(List.of(new ChatMessage(ChatRole.USER, "hi")));
        request.setEnableThinking(null);

        Map<String, Object> body = adapter.buildRequestBody(request);
        assertNull(body.get("generationConfig"));
    }

    @Test
    void buildRequestBodyThinkingEnabledNoBudget() {
        ChatRequest request = new ChatRequest();
        request.setModel("gemini-pro");
        request.setMessages(List.of(new ChatMessage(ChatRole.USER, "hi")));
        request.setEnableThinking(true);
        request.setThinkingBudget(null);

        Map<String, Object> body = adapter.buildRequestBody(request);
        @SuppressWarnings("unchecked")
        Map<String, Object> genConfig = (Map<String, Object>) body.get("generationConfig");
        assertNotNull(genConfig);
        @SuppressWarnings("unchecked")
        Map<String, Object> thinkingConfig = (Map<String, Object>) genConfig.get("thinkingConfig");
        assertNotNull(thinkingConfig);
        assertNull(thinkingConfig.get("thinkingBudget"));
    }

    @Test
    void buildRequestBodyWithSystemNullContent() {
        ChatRequest request = new ChatRequest();
        request.setModel("gemini-pro");
        ChatMessage systemMsg = new ChatMessage(ChatRole.SYSTEM, null);
        request.setMessages(List.of(systemMsg, new ChatMessage(ChatRole.USER, "hi")));

        Map<String, Object> body = adapter.buildRequestBody(request);
        assertNull(body.get("systemInstruction"));
    }

    @Test
    void buildRequestBodyWithToolRoleMessage() {
        ChatRequest request = new ChatRequest();
        request.setModel("gemini-pro");
        ChatMessage toolMsg = new ChatMessage(ChatRole.TOOL, "result");
        toolMsg.setName("fn-1");
        request.setMessages(List.of(toolMsg));

        Map<String, Object> body = adapter.buildRequestBody(request);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> contents = (List<Map<String, Object>>) body.get("contents");
        assertEquals(1, contents.size());
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> parts = (List<Map<String, Object>>) contents.get(0).get("parts");
        assertEquals(1, parts.size());
        assertNotNull(parts.get(0).get("functionResponse"));
    }

    @Test
    void buildRequestBodyWithContentParts() {
        ChatRequest request = new ChatRequest();
        request.setModel("gemini-pro");
        ChatMessage msg = new ChatMessage(ChatRole.USER, null);
        msg.setContentParts(List.of(
                new ChatMessage.ContentPart("text", "看图"),
                new ChatMessage.ContentPart("image_url", "http://a.png"),
                new ChatMessage.ContentPart("image_base64", "base64data")));
        request.setMessages(List.of(msg));

        Map<String, Object> body = adapter.buildRequestBody(request);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> contents = (List<Map<String, Object>>) body.get("contents");
        assertEquals(1, contents.size());
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> parts = (List<Map<String, Object>>) contents.get(0).get("parts");
        assertEquals(3, parts.size());
    }

    @Test
    void buildRequestBodyWithTools() {
        ChatRequest request = new ChatRequest();
        request.setModel("gemini-pro");
        request.setMessages(List.of(new ChatMessage(ChatRole.USER, "hi")));
        ToolParameter param = new ToolParameter("string", "city");
        ToolDefinition tool = new ToolDefinition("getWeather", "查天气", param);
        request.setTools(List.of(tool));

        Map<String, Object> body = adapter.buildRequestBody(request);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> tools = (List<Map<String, Object>>) body.get("tools");
        assertEquals(1, tools.size());
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> fns = (List<Map<String, Object>>) tools.get(0).get("functionDeclarations");
        assertEquals(1, fns.size());
        assertEquals("getWeather", fns.get(0).get("name"));
    }

    @Test
    void buildRequestBodyWithToolNoParameters() {
        ChatRequest request = new ChatRequest();
        request.setModel("gemini-pro");
        request.setMessages(List.of(new ChatMessage(ChatRole.USER, "hi")));
        ToolDefinition tool = new ToolDefinition("noParams", "无参工具", null);
        request.setTools(List.of(tool));

        Map<String, Object> body = adapter.buildRequestBody(request);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> tools = (List<Map<String, Object>>) body.get("tools");
        assertEquals(1, tools.size());
    }

    @Test
    void parseResponseNullCandidates() {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("candidates", null);
        ChatResponse resp = adapter.parseResponse(raw, "gemini-pro");
        assertNull(resp.getContent());
        assertNull(resp.getFinishReason());
    }

    @Test
    void parseResponseEmptyCandidates() {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("candidates", List.of());
        ChatResponse resp = adapter.parseResponse(raw, "gemini-pro");
        assertNull(resp.getContent());
    }

    @Test
    void parseResponseCandidatesNotMap() {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("candidates", List.of("not-a-map"));
        ChatResponse resp = adapter.parseResponse(raw, "gemini-pro");
        assertNull(resp.getContent());
    }

    @Test
    void parseResponseContentNotMap() {
        Map<String, Object> raw = new LinkedHashMap<>();
        List<Map<String, Object>> candidates = new java.util.ArrayList<>();
        Map<String, Object> candidate = new LinkedHashMap<>();
        candidate.put("content", "not-a-map");
        candidates.add(candidate);
        raw.put("candidates", candidates);
        ChatResponse resp = adapter.parseResponse(raw, "gemini-pro");
        assertNull(resp.getContent());
    }

    @Test
    void parseChunkInvalidStructure() {
        String sseData = "{\"candidates\":\"not-a-list\"}";
        ChatChunk chunk = adapter.parseChunk(sseData, "gemini-pro");
        assertNotNull(chunk);
        assertNull(chunk.getDelta());
    }

    @Test
    void parseChunkThoughtNullText() {
        String sseData = "{\"candidates\":[{\"content\":{\"parts\":[{\"thought\":true,\"text\":null}]}}]}";
        ChatChunk chunk = adapter.parseChunk(sseData, "gemini-pro");
        assertNotNull(chunk);
        assertNull(chunk.getReasoningDelta());
    }

    @Test
    void parseChunkTextNull() {
        String sseData = "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":null}]}}]}";
        ChatChunk chunk = adapter.parseChunk(sseData, "gemini-pro");
        assertNotNull(chunk);
        assertNull(chunk.getDelta());
    }

    @Test
    void mapRoleNullReturnsUser() {
        // 通过 buildRequestBody 触发 mapRole(null)
        ChatRequest request = new ChatRequest();
        request.setModel("gemini-pro");
        ChatMessage msg = new ChatMessage();
        msg.setRole(null);
        msg.setContent("hi");
        request.setMessages(List.of(msg));

        Map<String, Object> body = adapter.buildRequestBody(request);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> contents = (List<Map<String, Object>>) body.get("contents");
        assertEquals("user", contents.get(0).get("role"));
    }

    @Test
    void parseUsageNull() {
        Map<String, Object> raw = new LinkedHashMap<>();
        List<Map<String, Object>> candidates = new java.util.ArrayList<>();
        Map<String, Object> candidate = new LinkedHashMap<>();
        Map<String, Object> content = new LinkedHashMap<>();
        List<Map<String, Object>> parts = new java.util.ArrayList<>();
        Map<String, Object> textPart = new LinkedHashMap<>();
        textPart.put("text", "hello");
        parts.add(textPart);
        content.put("parts", parts);
        candidate.put("content", content);
        candidates.add(candidate);
        raw.put("candidates", candidates);
        // usageMetadata 为 null

        ChatResponse resp = adapter.parseResponse(raw, "gemini-pro");
        assertNull(resp.getUsage());
    }

    @Test
    void toolParamSchemaAllNulls() {
        ToolParameter param = new ToolParameter();
        // 通过 buildRequestBody 触发 toToolParamSchema 与所有字段为 null
        ToolDefinition tool = new ToolDefinition("empty", "空工具", param);
        ChatRequest request = new ChatRequest();
        request.setModel("gemini-pro");
        request.setMessages(List.of(new ChatMessage(ChatRole.USER, "hi")));
        request.setTools(List.of(tool));

        Map<String, Object> body = adapter.buildRequestBody(request);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> tools = (List<Map<String, Object>>) body.get("tools");
        assertEquals(1, tools.size());
    }
}
