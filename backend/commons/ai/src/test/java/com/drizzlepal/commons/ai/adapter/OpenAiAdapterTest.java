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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

    @Test
    void buildRequestBodyWithStopReasoningExtraTools() {
        ChatRequest request = new ChatRequest();
        request.setModel("gpt-4o");
        request.setMessages(List.of(new ChatMessage(ChatRole.USER, "hi")));
        request.setStop(List.of("###"));
        request.setReasoningEffort("high");
        Map<String, Object> extra = new LinkedHashMap<>();
        extra.put("user", "user-1");
        request.setExtra(extra);
        ToolParameter param = new ToolParameter("string", "city");
        ToolDefinition tool = new ToolDefinition("getWeather", "查天气", param);
        request.setTools(List.of(tool));

        Map<String, Object> body = adapter.buildRequestBody(request);
        assertEquals(List.of("###"), body.get("stop"));
        assertEquals("high", body.get("reasoning_effort"));
        assertEquals("user-1", body.get("user"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> tools = (List<Map<String, Object>>) body.get("tools");
        assertEquals(1, tools.size());
        assertEquals("function", tools.get(0).get("type"));
        @SuppressWarnings("unchecked")
        Map<String, Object> fn = (Map<String, Object>) tools.get(0).get("function");
        assertEquals("getWeather", fn.get("name"));
    }

    @Test
    void parseResponseWithToolCallsAndReasoning() {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("id", "chatcmpl-1");
        raw.put("model", "gpt-4o");
        List<Map<String, Object>> choices = new java.util.ArrayList<>();
        Map<String, Object> choice = new LinkedHashMap<>();
        choice.put("finish_reason", "tool_calls");
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("content", null);
        message.put("reasoning_content", "thinking...");
        List<Map<String, Object>> tcList = new java.util.ArrayList<>();
        Map<String, Object> tc = new LinkedHashMap<>();
        tc.put("id", "call-1");
        Map<String, Object> fn = new LinkedHashMap<>();
        fn.put("name", "getWeather");
        fn.put("arguments", "{\"city\":\"北京\"}");
        tc.put("function", fn);
        tcList.add(tc);
        message.put("tool_calls", tcList);
        choice.put("message", message);
        choices.add(choice);
        raw.put("choices", choices);
        raw.put("usage", Map.of("prompt_tokens", 10, "completion_tokens", 5, "total_tokens", 15));

        ChatResponse resp = adapter.parseResponse(raw, "gpt-4o");
        assertEquals("chatcmpl-1", resp.getId());
        assertEquals("tool_calls", resp.getFinishReason());
        assertEquals("thinking...", resp.getReasoningContent());
        assertTrue(resp.hasToolCalls());
        assertEquals(1, resp.getToolCalls().size());
        assertEquals("call-1", resp.getToolCalls().get(0).getId());
        assertEquals("getWeather", resp.getToolCalls().get(0).getName());
        assertEquals("{\"city\":\"北京\"}", resp.getToolCalls().get(0).getArguments());
        assertNotNull(resp.getUsage());
    }

    @Test
    void parseChunkWithReasoningDeltaAndException() {
        String sseData = "{\"id\":\"c1\",\"model\":\"gpt-4o\",\"choices\":[{\"delta\":{\"reasoning_content\":\"思考中\"},\"finish_reason\":null}]}";
        ChatChunk chunk = adapter.parseChunk(sseData, "gpt-4o");
        assertNotNull(chunk);
        assertEquals("思考中", chunk.getReasoningDelta());

        ChatChunk bad = adapter.parseChunk("not-json", "gpt-4o");
        assertNull(bad);
    }

    @Test
    void listModelsReturnsEmptyOnFailure() {
        List<ModelInfo> models = adapter.listModels("http://invalid", "key");
        assertTrue(models.isEmpty());
    }

    @Test
    void toOpenAiMessagesHandlesNullAndPartsAndName() {
        ChatMessage msg1 = new ChatMessage(null, null);
        ChatMessage msg2 = new ChatMessage(ChatRole.USER, null);
        msg2.setContentParts(List.of(new ChatMessage.ContentPart("text", "a"), new ChatMessage.ContentPart("image_url", "http://img.com/x.png")));
        msg2.setName("msg-2");
        ChatRequest request = new ChatRequest();
        request.setMessages(List.of(msg1, msg2));

        Map<String, Object> body = adapter.buildRequestBody(request);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> messages = (List<Map<String, Object>>) body.get("messages");
        assertEquals(2, messages.size());
        assertEquals("user", messages.get(0).get("role"));
        assertNull(messages.get(0).get("content"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> parts = (List<Map<String, Object>>) messages.get(1).get("content");
        assertEquals(2, parts.size());
        assertEquals("msg-2", messages.get(1).get("name"));
    }

    @Test
    void mapRoleNullReturnsUser() {
        // 通过 buildRequestBody 触发 mapRole(null)
        ChatRequest request = new ChatRequest();
        request.setModel("gpt-4o");
        ChatMessage msg = new ChatMessage();
        msg.setRole(null);
        msg.setContent("hi");
        request.setMessages(List.of(msg));
        Map<String, Object> body = adapter.buildRequestBody(request);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> messages = (List<Map<String, Object>>) body.get("messages");
        assertEquals("user", messages.get(0).get("role"));
    }

    @Test
    void parseChunkDoneMarkerReturnsNull() {
        TestIo.input("sse", "[DONE]");
        ChatChunk chunk = adapter.parseChunk("[DONE]", "gpt-4o");
        TestIo.output("chunk", "null");
        assertNull(chunk);
    }

    @Test
    void parseChunkDeltaNotMap() {
        String sseData = "{\"id\":\"c1\",\"choices\":[{\"delta\":\"not-a-map\"}]}";
        ChatChunk chunk = adapter.parseChunk(sseData, "gpt-4o");
        TestIo.output("delta", chunk != null ? chunk.getDelta() : null);
        assertNotNull(chunk);
        assertNull(chunk.getDelta());
        assertFalse(chunk.isDone()); // finish_reason 缺失 → done=false
    }

    @Test
    void parseChunkChoicesInvalidStructure() {
        // choices 非 List
        ChatChunk c1 = adapter.parseChunk("{\"choices\":\"x\"}", "gpt-4o");
        TestIo.output("c1", c1 != null ? "chunk" : "null");
        assertNotNull(c1);
        // choices 空
        ChatChunk c2 = adapter.parseChunk("{\"choices\":[]}", "gpt-4o");
        TestIo.output("c2", c2 != null ? "chunk" : "null");
        assertNotNull(c2);
        // 首元素非 Map
        ChatChunk c3 = adapter.parseChunk("{\"choices\":[\"x\"]}", "gpt-4o");
        TestIo.output("c3", c3 != null ? "chunk" : "null");
        assertNotNull(c3);
    }

    @Test
    void parseChunkNoReasoningAndNoUsage() {
        String sseData = "{\"id\":\"c1\",\"choices\":[{\"delta\":{\"content\":\"hi\"},\"finish_reason\":null}]}";
        ChatChunk chunk = adapter.parseChunk(sseData, "gpt-4o");
        TestIo.output("delta", chunk.getDelta());
        assertEquals("hi", chunk.getDelta());
        assertNull(chunk.getReasoningDelta());
        assertNull(chunk.getUsage());
        assertFalse(chunk.isDone());
    }

    @Test
    void parseResponseChoicesInvalidStructure() {
        Map<String, Object> raw1 = new LinkedHashMap<>();
        raw1.put("choices", "x");
        ChatResponse r1 = adapter.parseResponse(raw1, "gpt-4o");
        TestIo.output("r1", r1.getContent());
        assertNull(r1.getContent());

        Map<String, Object> raw2 = new LinkedHashMap<>();
        raw2.put("choices", List.of());
        ChatResponse r2 = adapter.parseResponse(raw2, "gpt-4o");
        TestIo.output("r2", r2.getContent());
        assertNull(r2.getContent());

        Map<String, Object> raw3 = new LinkedHashMap<>();
        raw3.put("choices", List.of("x"));
        ChatResponse r3 = adapter.parseResponse(raw3, "gpt-4o");
        TestIo.output("r3", r3.getContent());
        assertNull(r3.getContent());
    }

    @Test
    void parseResponseMessageNotMap() {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("choices", List.of(Map.of("finish_reason", "stop", "message", "not-a-map")));
        ChatResponse resp = adapter.parseResponse(raw, "gpt-4o");
        TestIo.output("finishReason", resp.getFinishReason());
        assertNull(resp.getContent());
        assertEquals("stop", resp.getFinishReason());
    }

    @Test
    void parseResponseNoReasoningNoToolCalls() {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("id", "c1");
        raw.put("choices", List.of(Map.of("finish_reason", "stop",
                "message", Map.of("content", "hi"))));
        ChatResponse resp = adapter.parseResponse(raw, "gpt-4o");
        TestIo.output("content", resp.getContent());
        assertEquals("hi", resp.getContent());
        assertNull(resp.getReasoningContent());
        assertFalse(resp.hasToolCalls());
    }

    @Test
    void parseResponseToolCallsInvalidStructures() {
        // tool_calls 为 null
        Map<String, Object> message1 = new LinkedHashMap<>();
        message1.put("content", "a");
        message1.put("tool_calls", null);
        Map<String, Object> raw1 = new LinkedHashMap<>();
        raw1.put("choices", List.of(Map.of("message", message1)));
        ChatResponse r1 = adapter.parseResponse(raw1, "gpt-4o");
        TestIo.output("r1", r1.hasToolCalls());
        assertFalse(r1.hasToolCalls());

        // tool_calls 非 List
        Map<String, Object> raw2 = new LinkedHashMap<>();
        raw2.put("choices", List.of(Map.of("message", Map.of("tool_calls", "x"))));
        ChatResponse r2 = adapter.parseResponse(raw2, "gpt-4o");
        TestIo.output("r2", r2.hasToolCalls());
        assertFalse(r2.hasToolCalls());

        // tool_calls 元素非 Map
        Map<String, Object> raw3 = new LinkedHashMap<>();
        raw3.put("choices", List.of(Map.of("message", Map.of("tool_calls", List.of("x")))));
        ChatResponse r3 = adapter.parseResponse(raw3, "gpt-4o");
        TestIo.output("r3", r3.hasToolCalls());
        assertFalse(r3.hasToolCalls());

        // function 非 Map
        Map<String, Object> raw4 = new LinkedHashMap<>();
        raw4.put("choices", List.of(Map.of("message", Map.of("tool_calls", List.of(Map.of("id", "t1", "function", "x"))))));
        ChatResponse r4 = adapter.parseResponse(raw4, "gpt-4o");
        TestIo.output("r4", r4.hasToolCalls());
        assertFalse(r4.hasToolCalls());
    }

    @Test
    void parseResponseUsageNull() {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("choices", List.of(Map.of("finish_reason", "stop", "message", Map.of("content", "hi"))));
        ChatResponse resp = adapter.parseResponse(raw, "gpt-4o");
        TestIo.output("usage", "null");
        assertNull(resp.getUsage());
    }

    @Test
    void buildRequestBodyWithImageBase64ContentPart() {
        ChatMessage.ContentPart b64 = new ChatMessage.ContentPart();
        b64.setType("image_base64");
        b64.setImageBase64("abc123");
        b64.setMediaType("image/png");
        ChatMessage msg = new ChatMessage(ChatRole.USER, null);
        msg.setContentParts(List.of(
                new ChatMessage.ContentPart("text", "看图"),
                new ChatMessage.ContentPart("image_url", "http://a.png"),
                b64));
        ChatRequest request = new ChatRequest();
        request.setModel("gpt-4o");
        request.setMessages(List.of(msg));

        Map<String, Object> body = adapter.buildRequestBody(request);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> messages = (List<Map<String, Object>>) body.get("messages");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> content = (List<Map<String, Object>>) messages.get(0).get("content");
        assertEquals(3, content.size());
        @SuppressWarnings("unchecked")
        Map<String, Object> b64Part = (Map<String, Object>) content.get(2);
        assertEquals("image_url", b64Part.get("type"));
        @SuppressWarnings("unchecked")
        Map<String, Object> url = (Map<String, Object>) b64Part.get("image_url");
        assertEquals("data:image/png;base64,abc123", url.get("url"));
    }

    @Test
    void buildRequestBodyToolNoParameters() {
        ChatRequest request = new ChatRequest();
        request.setModel("gpt-4o");
        request.setMessages(List.of(new ChatMessage(ChatRole.USER, "hi")));
        request.setTools(List.of(new ToolDefinition("noParams", "无参工具", null)));

        Map<String, Object> body = adapter.buildRequestBody(request);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> tools = (List<Map<String, Object>>) body.get("tools");
        assertEquals(1, tools.size());
        @SuppressWarnings("unchecked")
        Map<String, Object> fn = (Map<String, Object>) tools.get(0).get("function");
        assertNull(fn.get("parameters"));
    }

    @Test
    void buildRequestBodyTemperatureAndMaxTokensAndTopP() {
        ChatRequest request = new ChatRequest();
        request.setModel("gpt-4o");
        request.setMessages(List.of(new ChatMessage(ChatRole.USER, "hi")));
        request.setTemperature(0.3);
        request.setMaxTokens(123);
        request.setTopP(0.8);

        Map<String, Object> body = adapter.buildRequestBody(request);
        TestIo.output("temperature", body.get("temperature"));
        assertEquals(0.3, body.get("temperature"));
        assertEquals(123, body.get("max_tokens"));
        assertEquals(0.8, body.get("top_p"));
    }

    @Test
    void buildRequestBodySystemAndAssistantAndToolRoles() {
        ChatRequest request = new ChatRequest();
        request.setModel("gpt-4o");
        request.setMessages(List.of(
                new ChatMessage(ChatRole.SYSTEM, "system prompt"),
                new ChatMessage(ChatRole.ASSISTANT, "assistant reply"),
                new ChatMessage(ChatRole.TOOL, "tool result")));
        request.setMaxTokens(100);

        Map<String, Object> body = adapter.buildRequestBody(request);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> messages = (List<Map<String, Object>>) body.get("messages");
        assertEquals("system", messages.get(0).get("role"));
        assertEquals("assistant", messages.get(1).get("role"));
        assertEquals("tool", messages.get(2).get("role"));
    }
}
