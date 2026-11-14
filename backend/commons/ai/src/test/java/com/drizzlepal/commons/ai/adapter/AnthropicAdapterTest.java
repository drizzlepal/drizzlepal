package com.drizzlepal.commons.ai.adapter;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.drizzlepal.commons.ai.model.ChatMessage;
import com.drizzlepal.commons.ai.model.ChatRequest;
import com.drizzlepal.commons.ai.model.ChatResponse;
import com.drizzlepal.commons.ai.model.ChatRole;
import com.drizzlepal.commons.ai.model.ChatChunk;
import com.drizzlepal.commons.ai.model.ToolCallRequest;
import com.drizzlepal.commons.ai.model.ToolDefinition;
import com.drizzlepal.commons.ai.model.ToolParameter;
import com.drizzlepal.commons.test.TestIo;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AnthropicAdapterTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final AnthropicAdapter adapter = new AnthropicAdapter(objectMapper);

    @Test
    void supportsAnthropicType() {
        TestIo.input("providerType", "anthropic");
        assertTrue(adapter.supports("anthropic"));
    }

    @Test
    void doesNotSupportOtherTypes() {
        assertFalse(adapter.supports("openai"));
        assertFalse(adapter.supports("google"));
    }

    @Test
    void buildUrlStripsTrailingSlash() {
        assertEquals("https://api.example.com/v1/messages",
                adapter.buildUrl("https://api.example.com/", "claude-3"));
        assertEquals("https://api.example.com/v1/messages",
                adapter.buildUrl("https://api.example.com", "claude-3"));
    }

    @Test
    void buildHeaders() {
        Map<String, String> headers = adapter.buildHeaders("sk-test");
        assertEquals("sk-test", headers.get("x-api-key"));
        assertEquals("2023-06-01", headers.get("anthropic-version"));
        assertEquals("application/json", headers.get("Content-Type"));
    }

    @Test
    void buildRequestBodyWithSystemAndUserMessages() {
        ChatRequest request = new ChatRequest();
        request.setModel("claude-3");
        request.setMessages(List.of(
                new ChatMessage(ChatRole.SYSTEM, "你是助手"),
                new ChatMessage(ChatRole.USER, "你好")));
        request.setTemperature(0.5);
        request.setMaxTokens(500);

        Map<String, Object> body = adapter.buildRequestBody(request);
        assertEquals("claude-3", body.get("model"));
        assertEquals(500, body.get("max_tokens"));
        assertEquals(false, body.get("stream"));
        assertEquals("你是助手", body.get("system"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> messages = (List<Map<String, Object>>) body.get("messages");
        assertEquals(1, messages.size());
        assertEquals("user", messages.get(0).get("role"));
        assertEquals("你好", messages.get(0).get("content"));
    }

    @Test
    void buildRequestBodyWithThinking() {
        ChatRequest request = new ChatRequest();
        request.setModel("claude-3");
        request.setMessages(List.of(new ChatMessage(ChatRole.USER, "思考一下")));
        request.setEnableThinking(true);
        request.setThinkingBudget(2000);

        Map<String, Object> body = adapter.buildRequestBody(request);
        @SuppressWarnings("unchecked")
        Map<String, Object> thinking = (Map<String, Object>) body.get("thinking");
        assertEquals(true, thinking.get("enabled"));
        assertEquals(2000, thinking.get("budget_tokens"));
    }

    @Test
    void buildRequestBodyWithTools() {
        ChatRequest request = new ChatRequest();
        request.setModel("claude-3");
        request.setMessages(List.of(new ChatMessage(ChatRole.USER, "调用工具")));
        ToolParameter param = new ToolParameter("string", "城市");
        ToolDefinition tool = new ToolDefinition("getWeather", "查询天气", param);
        request.setTools(List.of(tool));

        Map<String, Object> body = adapter.buildRequestBody(request);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> tools = (List<Map<String, Object>>) body.get("tools");
        assertEquals(1, tools.size());
        assertEquals("getWeather", tools.get(0).get("name"));
    }

    @Test
    void buildRequestBodyWithToolMessage() {
        ChatRequest request = new ChatRequest();
        request.setModel("claude-3");
        request.setMessages(List.of(
                new ChatMessage(ChatRole.TOOL, "工具结果")));
        ((ChatMessage) request.getMessages().get(0)).setName("call-1");

        Map<String, Object> body = adapter.buildRequestBody(request);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> messages = (List<Map<String, Object>>) body.get("messages");
        assertEquals(1, messages.size());
        assertEquals("user", messages.get(0).get("role"));
    }

    @Test
    void parseResponseWithTextAndToolUse() {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("id", "msg-1");
        raw.put("model", "claude-3");
        raw.put("stop_reason", "tool_use");
        List<Map<String, Object>> content = new java.util.ArrayList<>();
        Map<String, Object> textBlock = new LinkedHashMap<>();
        textBlock.put("type", "text");
        textBlock.put("text", "你好");
        content.add(textBlock);
        Map<String, Object> toolBlock = new LinkedHashMap<>();
        toolBlock.put("type", "tool_use");
        toolBlock.put("id", "call-1");
        toolBlock.put("name", "getWeather");
        toolBlock.put("input", Map.of("city", "北京"));
        content.add(toolBlock);
        raw.put("content", content);
        raw.put("usage", Map.of("input_tokens", 10, "output_tokens", 5));

        ChatResponse resp = adapter.parseResponse(raw, "claude-3");
        assertEquals("msg-1", resp.getId());
        assertEquals("claude-3", resp.getModel());
        assertEquals("你好", resp.getContent());
        assertEquals("tool_use", resp.getFinishReason());
        assertNotNull(resp.getUsage());
        assertEquals(15, resp.getUsage().getTotalTokens());
        assertTrue(resp.hasToolCalls());
        assertEquals(1, resp.getToolCalls().size());
        assertEquals("call-1", resp.getToolCalls().get(0).getId());
        assertEquals("getWeather", resp.getToolCalls().get(0).getName());
    }

    @Test
    void parseResponseWithThinking() {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("id", "msg-2");
        raw.put("model", "claude-3");
        raw.put("stop_reason", "stop");
        List<Map<String, Object>> content = new java.util.ArrayList<>();
        Map<String, Object> textBlock = new LinkedHashMap<>();
        textBlock.put("type", "text");
        textBlock.put("text", "答案");
        content.add(textBlock);
        Map<String, Object> thinkingBlock = new LinkedHashMap<>();
        thinkingBlock.put("type", "thinking");
        thinkingBlock.put("thinking", "思考中...");
        content.add(thinkingBlock);
        raw.put("content", content);

        ChatResponse resp = adapter.parseResponse(raw, "claude-3");
        assertEquals("答案", resp.getContent());
        assertEquals("思考中...", resp.getReasoningContent());
    }

    @Test
    void parseChunkTextDelta() {
        String sseData = "{\"type\":\"content_block_delta\",\"delta\":{\"type\":\"text_delta\",\"text\":\"Hi\"}}";
        ChatChunk chunk = adapter.parseChunk(sseData, "claude-3");
        assertNotNull(chunk);
        assertEquals("Hi", chunk.getDelta());
        assertFalse(chunk.isDone());
    }

    @Test
    void parseChunkThinkingDelta() {
        String sseData = "{\"type\":\"content_block_delta\",\"delta\":{\"type\":\"thinking_delta\",\"thinking\":\"思考\"}}";
        ChatChunk chunk = adapter.parseChunk(sseData, "claude-3");
        assertNotNull(chunk);
        assertEquals("思考", chunk.getReasoningDelta());
    }

    @Test
    void parseChunkMessageDeltaDone() {
        String sseData = "{\"type\":\"message_delta\",\"delta\":{\"stop_reason\":\"stop\"}}";
        ChatChunk chunk = adapter.parseChunk(sseData, "claude-3");
        assertNotNull(chunk);
        assertEquals("stop", chunk.getFinishReason());
        assertTrue(chunk.isDone());
    }

    @Test
    void parseChunkMessageStop() {
        String sseData = "{\"type\":\"message_stop\"}";
        ChatChunk chunk = adapter.parseChunk(sseData, "claude-3");
        assertNotNull(chunk);
        assertTrue(chunk.isDone());
    }

    @Test
    void parseChunkExceptionReturnsNull() {
        ChatChunk chunk = adapter.parseChunk("invalid-json", "claude-3");
        assertNull(chunk);
    }

    @Test
    void buildRequestBodyMaxTokensNullDefaultsTo4096() {
        ChatRequest request = new ChatRequest();
        request.setModel("claude-3");
        request.setMessages(List.of(new ChatMessage(ChatRole.USER, "hi")));
        // maxTokens/temperature/topP/stop/enableThinking/extra/tools 全部为 null

        Map<String, Object> body = adapter.buildRequestBody(request);
        assertEquals(4096, body.get("max_tokens"));
        assertNull(body.get("temperature"));
        assertNull(body.get("top_p"));
        assertNull(body.get("stop_sequences"));
        assertNull(body.get("thinking"));
        assertNull(body.get("tools"));
    }

    @Test
    void buildRequestBodyThinkingEnabledNoBudget() {
        ChatRequest request = new ChatRequest();
        request.setModel("claude-3");
        request.setMessages(List.of(new ChatMessage(ChatRole.USER, "hi")));
        request.setEnableThinking(true);
        request.setThinkingBudget(null);

        Map<String, Object> body = adapter.buildRequestBody(request);
        @SuppressWarnings("unchecked")
        Map<String, Object> thinking = (Map<String, Object>) body.get("thinking");
        assertNotNull(thinking);
        assertEquals(true, thinking.get("enabled"));
        assertNull(thinking.get("budget_tokens"));
    }

    @Test
    void buildRequestBodyWithContentParts() {
        ChatRequest request = new ChatRequest();
        request.setModel("claude-3");
        ChatMessage msg = new ChatMessage(ChatRole.USER, null);
        msg.setContentParts(List.of(
                new ChatMessage.ContentPart("text", "看图"),
                new ChatMessage.ContentPart("image_url", "http://a.png"),
                new ChatMessage.ContentPart("image_base64", "base64data")));
        request.setMessages(List.of(msg));

        Map<String, Object> body = adapter.buildRequestBody(request);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> messages = (List<Map<String, Object>>) body.get("messages");
        assertEquals(1, messages.size());
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> content = (List<Map<String, Object>>) messages.get(0).get("content");
        assertEquals(3, content.size());
        // image_url → type=image source.type=url
        @SuppressWarnings("unchecked")
        Map<String, Object> urlBlock = (Map<String, Object>) content.get(1);
        assertEquals("image", urlBlock.get("type"));
        @SuppressWarnings("unchecked")
        Map<String, Object> urlSource = (Map<String, Object>) urlBlock.get("source");
        assertEquals("url", urlSource.get("type"));
        // image_base64 → type=image source.type=base64，mediaType 为 null 时默认 image/jpeg
        @SuppressWarnings("unchecked")
        Map<String, Object> b64Block = (Map<String, Object>) content.get(2);
        assertEquals("image", b64Block.get("type"));
        @SuppressWarnings("unchecked")
        Map<String, Object> b64Source = (Map<String, Object>) b64Block.get("source");
        assertEquals("base64", b64Source.get("type"));
        assertEquals("image/jpeg", b64Source.get("media_type"));
    }

    @Test
    void buildRequestBodyWithImageBase64AndMediaType() {
        ChatRequest request = new ChatRequest();
        request.setModel("claude-3");
        ChatMessage.ContentPart part = new ChatMessage.ContentPart();
        part.setType("image_base64");
        part.setImageBase64("data");
        part.setMediaType("image/png");
        ChatMessage msg = new ChatMessage(ChatRole.USER, null);
        msg.setContentParts(List.of(part));
        request.setMessages(List.of(msg));

        Map<String, Object> body = adapter.buildRequestBody(request);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> messages = (List<Map<String, Object>>) body.get("messages");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> content = (List<Map<String, Object>>) messages.get(0).get("content");
        @SuppressWarnings("unchecked")
        Map<String, Object> block = (Map<String, Object>) content.get(0);
        @SuppressWarnings("unchecked")
        Map<String, Object> source = (Map<String, Object>) block.get("source");
        assertEquals("image/png", source.get("media_type"));
    }

    @Test
    void buildRequestBodyAssistantRoleAndMapRoleNull() {
        ChatRequest request = new ChatRequest();
        request.setModel("claude-3");
        ChatMessage assistant = new ChatMessage(ChatRole.ASSISTANT, "回复");
        ChatMessage nullRole = new ChatMessage();
        nullRole.setRole(null);
        nullRole.setContent("hi");
        request.setMessages(List.of(assistant, nullRole));

        Map<String, Object> body = adapter.buildRequestBody(request);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> messages = (List<Map<String, Object>>) body.get("messages");
        assertEquals("assistant", messages.get(0).get("role"));
        assertEquals("user", messages.get(1).get("role"));
    }

    @Test
    void parseResponseContentNotList() {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("id", "msg-1");
        raw.put("content", "not-a-list"); // content 不是 List
        ChatResponse resp = adapter.parseResponse(raw, "claude-3");
        assertEquals("msg-1", resp.getId());
        assertNull(resp.getContent());
    }

    @Test
    void parseResponseBlockNotMapAndUnknownType() {
        Map<String, Object> raw = new LinkedHashMap<>();
        List<Object> content = new java.util.ArrayList<>();
        content.add("not-a-map"); // block 不是 Map
        Map<String, Object> unknown = new LinkedHashMap<>();
        unknown.put("type", "other"); // 未知 type
        content.add(unknown);
        raw.put("content", content);
        ChatResponse resp = adapter.parseResponse(raw, "claude-3");
        assertNull(resp.getContent());
    }

    @Test
    void parseResponseToolUseNullInput() {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("id", "msg-1");
        raw.put("stop_reason", "tool_use");
        List<Map<String, Object>> content = new java.util.ArrayList<>();
        Map<String, Object> toolBlock = new LinkedHashMap<>();
        toolBlock.put("type", "tool_use");
        toolBlock.put("id", "call-1");
        toolBlock.put("name", "fn");
        toolBlock.put("input", null); // input 为 null → args="{}"
        content.add(toolBlock);
        raw.put("content", content);

        ChatResponse resp = adapter.parseResponse(raw, "claude-3");
        assertTrue(resp.hasToolCalls());
        assertEquals("{}", resp.getToolCalls().get(0).getArguments());
    }

    @Test
    void parseResponseUsageNull() {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("id", "msg-1");
        List<Map<String, Object>> content = new java.util.ArrayList<>();
        Map<String, Object> textBlock = new LinkedHashMap<>();
        textBlock.put("type", "text");
        textBlock.put("text", "hi");
        content.add(textBlock);
        raw.put("content", content);
        // usage 缺失

        ChatResponse resp = adapter.parseResponse(raw, "claude-3");
        assertNull(resp.getUsage());
        assertEquals("hi", resp.getContent());
    }

    @Test
    void parseChunkContentBlockDeltaWithoutMapDelta() {
        String sseData = "{\"type\":\"content_block_delta\",\"delta\":\"not-a-map\"}";
        ChatChunk chunk = adapter.parseChunk(sseData, "claude-3");
        assertNotNull(chunk);
        assertNull(chunk.getDelta());
    }

    @Test
    void parseChunkMessageDeltaWithoutMapDelta() {
        String sseData = "{\"type\":\"message_delta\",\"delta\":\"not-a-map\",\"usage\":{\"input_tokens\":3,\"output_tokens\":2}}";
        ChatChunk chunk = adapter.parseChunk(sseData, "claude-3");
        assertNotNull(chunk);
        // delta 不是 Map → finishReason 为 null → done=false
        assertFalse(chunk.isDone());
        assertNotNull(chunk.getUsage());
    }

    @Test
    void parseChunkMessageDeltaNullStopReason() {
        String sseData = "{\"type\":\"message_delta\",\"delta\":{\"stop_reason\":null}}";
        ChatChunk chunk = adapter.parseChunk(sseData, "claude-3");
        assertNotNull(chunk);
        assertNull(chunk.getFinishReason());
        assertFalse(chunk.isDone());
    }

    @Test
    void parseChunkUnknownTypeAndWithMessage() {
        String sseData = "{\"type\":\"message_start\",\"message\":{\"id\":\"msg-9\"}}";
        ChatChunk chunk = adapter.parseChunk(sseData, "claude-3");
        assertNotNull(chunk);
        assertEquals("msg-9", chunk.getId());
        assertFalse(chunk.isDone());
    }

    @Test
    void buildRequestBodyToolNoParameters() {
        ChatRequest request = new ChatRequest();
        request.setModel("claude-3");
        request.setMessages(List.of(new ChatMessage(ChatRole.USER, "hi")));
        ToolDefinition tool = new ToolDefinition("noParams", "无参工具", null);
        request.setTools(List.of(tool));

        Map<String, Object> body = adapter.buildRequestBody(request);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> tools = (List<Map<String, Object>>) body.get("tools");
        assertEquals(1, tools.size());
        assertNull(tools.get(0).get("input_schema"));
    }

    @Test
    void toolParamSchemaAllFieldsNull() {
        ToolParameter param = new ToolParameter();
        ToolDefinition tool = new ToolDefinition("empty", "空工具", param);
        ChatRequest request = new ChatRequest();
        request.setModel("claude-3");
        request.setMessages(List.of(new ChatMessage(ChatRole.USER, "hi")));
        request.setTools(List.of(tool));

        Map<String, Object> body = adapter.buildRequestBody(request);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> tools = (List<Map<String, Object>>) body.get("tools");
        @SuppressWarnings("unchecked")
        Map<String, Object> schema = (Map<String, Object>) tools.get(0).get("input_schema");
        assertNotNull(schema);
        assertEquals(1, schema.size()); // 只有 type
    }
}
