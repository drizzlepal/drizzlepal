package com.drizzlepal.commons.ai.adapter;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.drizzlepal.commons.ai.model.ChatChunk;
import com.drizzlepal.commons.ai.model.ChatMessage;
import com.drizzlepal.commons.ai.model.ChatRequest;
import com.drizzlepal.commons.ai.model.ChatResponse;
import com.drizzlepal.commons.ai.model.ChatRole;
import com.drizzlepal.commons.ai.model.ModelInfo;
import com.drizzlepal.commons.ai.model.ToolCallRequest;
import com.drizzlepal.commons.ai.model.ToolDefinition;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * OpenAI 兼容适配器（兜底）。
 *
 * <p>
 * 适配 OpenAI、DeepSeek、ZAI、Moonshot 等使用 OpenAI 协议的 provider。
 * </p>
 */
public class OpenAiAdapter implements AiAdapter {

    /** 日志记录器 */
    private static final Logger log = LoggerFactory.getLogger(OpenAiAdapter.class);
    /** Jackson 通用 Map 类型引用，用于反序列化 provider 原始响应 */
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    /** JSON 序列化/反序列化工具 */
    private final ObjectMapper objectMapper;

    /**
     * 构造 OpenAI 适配器。
     *
     * @param objectMapper JSON 对象映射器
     */
    public OpenAiAdapter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean supports(String providerType) {
        return "openai".equals(providerType);
    }

    @Override
    public String buildUrl(String baseUrl, String model) {
        return baseUrl.replaceAll("/+$", "") + "/chat/completions";
    }

    @Override
    public Map<String, String> buildHeaders(String apiKey) {
        return Map.of("Authorization", "Bearer " + apiKey, "Content-Type", "application/json");
    }

    @Override
    public Map<String, Object> buildRequestBody(ChatRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", request.getModel());
        body.put("messages", toOpenAiMessages(request.getMessages()));
        body.put("stream", request.isStream());
        if (request.getTemperature() != null) {
            body.put("temperature", request.getTemperature());
        }
        if (request.getMaxTokens() != null) {
            body.put("max_tokens", request.getMaxTokens());
        }
        if (request.getTopP() != null) {
            body.put("top_p", request.getTopP());
        }
        if (request.getStop() != null && !request.getStop().isEmpty()) {
            body.put("stop", request.getStop());
        }
        // reasoning: o1/o3 系列用 reasoning_effort
        if (request.getReasoningEffort() != null) {
            body.put("reasoning_effort", request.getReasoningEffort());
        }
        if (request.getExtra() != null) {
            body.putAll(request.getExtra());
        }
        // tools
        if (request.getTools() != null && !request.getTools().isEmpty()) {
            body.put("tools", toOpenAiTools(request.getTools()));
        }
        return body;
    }

    @Override
    @SuppressWarnings("unchecked")
    public ChatResponse parseResponse(Map<String, Object> raw, String model) {
        ChatResponse resp = new ChatResponse();
        resp.setId(getString(raw, "id"));
        resp.setModel(getString(raw, "model"));
        resp.setRaw(raw);

        // choices[0].message.content + reasoning_content
        Object choices = raw.get("choices");
        if (choices instanceof List<?> list && !list.isEmpty() && list.get(0) instanceof Map<?, ?> first) {
            Object message = first.get("message");
            if (message instanceof Map<?, ?> msg) {
                resp.setContent(msg.get("content") != null ? msg.get("content").toString() : null);
                // o1/o3 reasoning_content
                Object reasoning = msg.get("reasoning_content");
                if (reasoning != null) {
                    resp.setReasoningContent(reasoning.toString());
                }
                // tool_calls
                Object toolCallsObj = msg.get("tool_calls");
                if (toolCallsObj instanceof List<?> tcList && !tcList.isEmpty()) {
                    List<ToolCallRequest> toolCalls = new ArrayList<>();
                    for (Object tc : tcList) {
                        if (tc instanceof Map<?, ?> tcMap) {
                            String id = getString(tcMap, "id");
                            Object fn = tcMap.get("function");
                            if (fn instanceof Map<?, ?> fnMap) {
                                toolCalls.add(new ToolCallRequest(id, getString(fnMap, "name"),
                                        getString(fnMap, "arguments")));
                            }
                        }
                    }
                    resp.setToolCalls(toolCalls);
                }
            }
            resp.setFinishReason(getString(first, "finish_reason"));
        }

        resp.setUsage(parseUsage(raw.get("usage")));
        return resp;
    }

    @Override
    @SuppressWarnings("unchecked")
    public ChatChunk parseChunk(String sseData, String model) {
        if ("[DONE]".equals(sseData)) {
            return null;
        }
        try {
            Map<String, Object> map = objectMapper.readValue(sseData, MAP_TYPE);
            ChatChunk chunk = new ChatChunk();
            chunk.setId(getString(map, "id"));
            chunk.setModel(getString(map, "model"));

            Object choices = map.get("choices");
            if (choices instanceof List<?> list && !list.isEmpty() && list.get(0) instanceof Map<?, ?> first) {
                Object delta = first.get("delta");
                if (delta instanceof Map<?, ?> d) {
                    chunk.setDelta(d.get("content") != null ? d.get("content").toString() : "");
                    // reasoning_content delta
                    Object reasoning = d.get("reasoning_content");
                    if (reasoning != null) {
                        chunk.setReasoningDelta(reasoning.toString());
                    }
                }
                chunk.setFinishReason(getString(first, "finish_reason"));
            }

            chunk.setUsage(parseUsage(map.get("usage")));
            chunk.setDone(chunk.getFinishReason() != null);
            return chunk;
        } catch (Exception e) {
            log.warn("OpenAI SSE chunk 解析失败: {}", sseData, e);
            return null;
        }
    }

    @Override
    public List<ModelInfo> listModels(String baseUrl, String apiKey) {
        try {
            String url = baseUrl.replaceAll("/+$", "") + "/models";
            java.net.http.HttpClient client = java.net.http.HttpClient.newHttpClient();
            java.net.http.HttpRequest req = java.net.http.HttpRequest.newBuilder().uri(java.net.URI.create(url))
                    .header("Authorization", "Bearer " + apiKey).GET().build();
            java.net.http.HttpResponse<String> resp = client.send(req,
                    java.net.http.HttpResponse.BodyHandlers.ofString());

            Map<String, Object> body = objectMapper.readValue(resp.body(), MAP_TYPE);
            List<ModelInfo> models = new ArrayList<>();
            Object data = body.get("data");
            if (data instanceof List<?> list) {
                for (Object item : list) {
                    if (item instanceof Map<?, ?> m) {
                        ModelInfo info = new ModelInfo("openai", String.valueOf(m.get("id")));
                        info.setOwnedBy(m.get("owned_by") != null ? m.get("owned_by").toString() : null);
                        models.add(info);
                    }
                }
            }
            return models;
        } catch (Exception e) {
            log.warn("OpenAI 模型发现失败 baseUrl={}", baseUrl, e);
            return java.util.Collections.emptyList();
        }
    }

    private List<Map<String, Object>> toOpenAiMessages(List<ChatMessage> messages) {
        if (messages == null) {
            return List.of();
        }
        List<Map<String, Object>> result = new ArrayList<>(messages.size());
        for (ChatMessage msg : messages) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("role", mapRole(msg.getRole()));
            // 支持多模态 content
            if (msg.getContentParts() != null && !msg.getContentParts().isEmpty()) {
                m.put("content", toOpenAiContentParts(msg.getContentParts()));
            } else {
                m.put("content", msg.getContent());
            }
            if (msg.getName() != null) {
                m.put("name", msg.getName());
            }
            result.add(m);
        }
        return result;
    }

    private List<Map<String, Object>> toOpenAiTools(List<ToolDefinition> tools) {
        List<Map<String, Object>> result = new ArrayList<>(tools.size());
        for (ToolDefinition tool : tools) {
            Map<String, Object> fn = new LinkedHashMap<>();
            fn.put("name", tool.getName());
            fn.put("description", tool.getDescription());
            if (tool.getParameters() != null) {
                fn.put("parameters", toToolParamSchema(tool.getParameters()));
            }
            Map<String, Object> wrapper = new LinkedHashMap<>();
            wrapper.put("type", "function");
            wrapper.put("function", fn);
            result.add(wrapper);
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> toToolParamSchema(com.drizzlepal.commons.ai.model.ToolParameter param) {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", param.getType());
        if (param.getDescription() != null) {
            schema.put("description", param.getDescription());
        }
        if (param.getEnumValues() != null) {
            schema.put("enum", List.of(param.getEnumValues()));
        }
        if (param.getProperties() != null) {
            Map<String, Object> props = new LinkedHashMap<>();
            for (var entry : param.getProperties().entrySet()) {
                props.put(entry.getKey(), toToolParamSchema(entry.getValue()));
            }
            schema.put("properties", props);
        }
        if (param.getRequired() != null) {
            schema.put("required", List.of(param.getRequired()));
        }
        if (param.getItems() != null) {
            schema.put("items", toToolParamSchema(param.getItems()));
        }
        return schema;
    }

    private List<Map<String, Object>> toOpenAiContentParts(List<ChatMessage.ContentPart> parts) {
        List<Map<String, Object>> result = new ArrayList<>(parts.size());
        for (ChatMessage.ContentPart part : parts) {
            Map<String, Object> p = new LinkedHashMap<>();
            if ("text".equals(part.getType())) {
                p.put("type", "text");
                p.put("text", part.getText());
            } else if ("image_url".equals(part.getType())) {
                p.put("type", "image_url");
                p.put("image_url", Map.of("url", part.getImageUrl()));
            } else if ("image_base64".equals(part.getType())) {
                p.put("type", "image_url");
                String mediaType = part.getMediaType() != null ? part.getMediaType() : "image/jpeg";
                p.put("image_url", Map.of("url", "data:" + mediaType + ";base64," + part.getImageBase64()));
            }
            result.add(p);
        }
        return result;
    }

    private String mapRole(ChatRole role) {
        if (role == null) {
            return "user";
        }
        return switch (role) {
            case SYSTEM -> "system";
            case USER -> "user";
            case ASSISTANT -> "assistant";
            case TOOL -> "tool";
        };
    }

    private ChatResponse.Usage parseUsage(Object usageObj) {
        if (usageObj instanceof Map<?, ?> m) {
            ChatResponse.Usage usage = new ChatResponse.Usage();
            usage.setPromptTokens(getInt(m, "prompt_tokens"));
            usage.setCompletionTokens(getInt(m, "completion_tokens"));
            usage.setTotalTokens(getInt(m, "total_tokens"));
            return usage;
        }
        return null;
    }

    private String getString(Map<?, ?> map, String key) {
        Object val = map.get(key);
        return val != null ? val.toString() : null;
    }

    private int getInt(Map<?, ?> map, String key) {
        Object val = map.get(key);
        if (val instanceof Number n) {
            return n.intValue();
        }
        return 0;
    }
}
