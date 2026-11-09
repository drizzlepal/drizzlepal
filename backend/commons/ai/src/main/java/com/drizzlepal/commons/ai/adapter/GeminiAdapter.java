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
 * Google Gemini API 适配器。
 *
 * <p>
 * API 文档：https://ai.google.dev/gemini-api/docs
 * </p>
 */
public class GeminiAdapter implements AiAdapter {

    /** 日志记录器 */
    private static final Logger log = LoggerFactory.getLogger(GeminiAdapter.class);
    /** Jackson 通用 Map 类型引用，用于反序列化 provider 原始响应 */
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    /** JSON 序列化/反序列化工具 */
    private final ObjectMapper objectMapper;

    /**
     * 构造 Gemini 适配器。
     *
     * @param objectMapper JSON 对象映射器
     */
    public GeminiAdapter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean supports(String providerType) {
        return "google".equals(providerType);
    }

    @Override
    public String buildUrl(String baseUrl, String model) {
        String base = baseUrl.replaceAll("/+$", "");
        return base + "/v1beta/models/" + model + ":generateContent";
    }

    @Override
    public Map<String, String> buildHeaders(String apiKey) {
        return Map.of("Content-Type", "application/json");
    }

    @Override
    public Map<String, Object> buildRequestBody(ChatRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("contents", toGeminiContents(request.getMessages()));

        // generationConfig
        Map<String, Object> genConfig = new LinkedHashMap<>();
        if (request.getTemperature() != null) {
            genConfig.put("temperature", request.getTemperature());
        }
        if (request.getMaxTokens() != null) {
            genConfig.put("maxOutputTokens", request.getMaxTokens());
        }
        if (request.getTopP() != null) {
            genConfig.put("topP", request.getTopP());
        }
        if (request.getStop() != null && !request.getStop().isEmpty()) {
            genConfig.put("stopSequences", request.getStop());
        }
        // reasoning: Gemini thinking
        if (Boolean.TRUE.equals(request.getEnableThinking())) {
            Map<String, Object> thinkingConfig = new LinkedHashMap<>();
            thinkingConfig.put("thinkingEnabled", true);
            if (request.getThinkingBudget() != null) {
                thinkingConfig.put("thinkingBudget", request.getThinkingBudget());
            }
            genConfig.put("thinkingConfig", thinkingConfig);
        }
        if (!genConfig.isEmpty()) {
            body.put("generationConfig", genConfig);
        }

        if (request.getExtra() != null) {
            body.putAll(request.getExtra());
        }
        // tools
        if (request.getTools() != null && !request.getTools().isEmpty()) {
            body.put("tools", toGeminiTools(request.getTools()));
        }
        // system instructions
        List<String> systemPrompts = new ArrayList<>();
        for (ChatMessage msg : request.getMessages()) {
            if (msg.getRole() == ChatRole.SYSTEM && msg.getContent() != null) {
                systemPrompts.add(msg.getContent());
            }
        }
        if (!systemPrompts.isEmpty()) {
            body.put("systemInstruction", Map.of("parts", List.of(Map.of("text", String.join("\n\n", systemPrompts)))));
        }
        return body;
    }

    @Override
    @SuppressWarnings("unchecked")
    public ChatResponse parseResponse(Map<String, Object> raw, String model) {
        ChatResponse resp = new ChatResponse();
        resp.setModel(model);
        resp.setRaw(raw);

        // candidates[0].content.parts
        Object candidates = raw.get("candidates");
        if (candidates instanceof List<?> list && !list.isEmpty() && list.get(0) instanceof Map<?, ?> first) {
            Object content = first.get("content");
            if (content instanceof Map<?, ?> c) {
                Object parts = c.get("parts");
                if (parts instanceof List<?> partList) {
                    StringBuilder textBuilder = new StringBuilder();
                    StringBuilder thoughtBuilder = new StringBuilder();
                    List<ToolCallRequest> toolCalls = new ArrayList<>();
                    int tcIndex = 0;
                    for (Object part : partList) {
                        if (part instanceof Map<?, ?> p) {
                            Object text = p.get("text");
                            Object thought = p.get("thought");
                            Object functionCall = p.get("functionCall");
                            if (Boolean.TRUE.equals(thought) && text != null) {
                                thoughtBuilder.append(text);
                            } else if (functionCall instanceof Map<?, ?> fc) {
                                String name = getString(fc, "name");
                                Object args = fc.get("args");
                                String argsStr = args != null ? objectMapper.valueToTree(args).toString() : "{}";
                                toolCalls.add(new ToolCallRequest("tc-" + (tcIndex++), name, argsStr));
                            } else if (text != null) {
                                textBuilder.append(text);
                            }
                        }
                    }
                    resp.setContent(textBuilder.length() > 0 ? textBuilder.toString() : null);
                    resp.setReasoningContent(thoughtBuilder.length() > 0 ? thoughtBuilder.toString() : null);
                    if (!toolCalls.isEmpty()) {
                        resp.setToolCalls(toolCalls);
                    }
                }
            }
            Object finishReason = first.get("finishReason");
            resp.setFinishReason(finishReason != null ? finishReason.toString() : null);
        }

        resp.setUsage(parseUsage(raw.get("usageMetadata")));
        return resp;
    }

    @Override
    @SuppressWarnings("unchecked")
    public ChatChunk parseChunk(String sseData, String model) {
        try {
            Map<String, Object> map = objectMapper.readValue(sseData, MAP_TYPE);
            ChatChunk chunk = new ChatChunk();
            chunk.setModel(model);

            Object candidates = map.get("candidates");
            if (candidates instanceof List<?> list && !list.isEmpty() && list.get(0) instanceof Map<?, ?> first) {
                Object content = first.get("content");
                if (content instanceof Map<?, ?> c) {
                    Object parts = c.get("parts");
                    if (parts instanceof List<?> partList) {
                        for (Object part : partList) {
                            if (part instanceof Map<?, ?> p) {
                                Object text = p.get("text");
                                Object thought = p.get("thought");
                                if (Boolean.TRUE.equals(thought) && text != null) {
                                    chunk.setReasoningDelta(text.toString());
                                } else if (text != null) {
                                    chunk.setDelta(text.toString());
                                }
                            }
                        }
                    }
                }
                Object finishReason = first.get("finishReason");
                if (finishReason != null) {
                    chunk.setFinishReason(finishReason.toString());
                    chunk.setDone(true);
                }
            }

            chunk.setUsage(parseUsage(map.get("usageMetadata")));
            return chunk;
        } catch (Exception e) {
            log.warn("Gemini SSE chunk 解析失败: {}", sseData, e);
            return null;
        }
    }

    @Override
    public List<ModelInfo> listModels(String baseUrl, String apiKey) {
        try {
            String url = baseUrl.replaceAll("/+$", "") + "/v1beta/models?key=" + apiKey;
            java.net.http.HttpClient client = java.net.http.HttpClient.newHttpClient();
            java.net.http.HttpRequest req = java.net.http.HttpRequest.newBuilder().uri(java.net.URI.create(url))
                    .header("Content-Type", "application/json").GET().build();
            java.net.http.HttpResponse<String> resp = client.send(req,
                    java.net.http.HttpResponse.BodyHandlers.ofString());

            Map<String, Object> body = objectMapper.readValue(resp.body(), MAP_TYPE);
            List<ModelInfo> models = new ArrayList<>();
            Object data = body.get("models");
            if (data instanceof List<?> list) {
                for (Object item : list) {
                    if (item instanceof Map<?, ?> m) {
                        String name = String.valueOf(m.get("name"));
                        String id = name.contains("/") ? name.substring(name.lastIndexOf('/') + 1) : name;
                        ModelInfo info = new ModelInfo("google", id);
                        info.setDisplayName(m.get("displayName") != null ? m.get("displayName").toString() : null);
                        models.add(info);
                    }
                }
            }
            return models;
        } catch (Exception e) {
            log.warn("Gemini 模型发现失败 baseUrl={}", baseUrl, e);
            return java.util.Collections.emptyList();
        }
    }

    private List<Map<String, Object>> toGeminiContents(List<ChatMessage> messages) {
        if (messages == null) {
            return List.of();
        }
        List<Map<String, Object>> contents = new ArrayList<>();
        for (ChatMessage msg : messages) {
            // Gemini: system 通过 systemInstruction 处理，跳过
            if (msg.getRole() == ChatRole.SYSTEM) {
                continue;
            }
            Map<String, Object> content = new LinkedHashMap<>();
            content.put("role", mapRole(msg.getRole()));
            // 工具调用结果
            if (msg.getRole() == ChatRole.TOOL) {
                Map<String, Object> fnResponse = new LinkedHashMap<>();
                fnResponse.put("name", msg.getName());
                fnResponse.put("response", Map.of("result", msg.getContent()));
                content.put("parts", List.of(Map.of("functionResponse", fnResponse)));
            } else if (msg.getContentParts() != null && !msg.getContentParts().isEmpty()) {
                content.put("parts", toGeminiParts(msg.getContentParts()));
            } else {
                content.put("parts", List.of(Map.of("text", msg.getContent())));
            }
            contents.add(content);
        }
        return contents;
    }

    private List<Map<String, Object>> toGeminiTools(List<ToolDefinition> tools) {
        List<Map<String, Object>> result = new ArrayList<>();
        Map<String, Object> funcDeclarations = new LinkedHashMap<>();
        List<Map<String, Object>> funcs = new ArrayList<>();
        for (ToolDefinition tool : tools) {
            Map<String, Object> fn = new LinkedHashMap<>();
            fn.put("name", tool.getName());
            fn.put("description", tool.getDescription());
            if (tool.getParameters() != null) {
                fn.put("parameters", toToolParamSchema(tool.getParameters()));
            }
            funcs.add(fn);
        }
        funcDeclarations.put("functionDeclarations", funcs);
        result.add(funcDeclarations);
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

    private List<Map<String, Object>> toGeminiParts(List<ChatMessage.ContentPart> parts) {
        List<Map<String, Object>> result = new ArrayList<>(parts.size());
        for (ChatMessage.ContentPart part : parts) {
            Map<String, Object> p = new LinkedHashMap<>();
            if ("text".equals(part.getType())) {
                p.put("text", part.getText());
            } else if ("image_url".equals(part.getType())) {
                Map<String, Object> inlineData = new LinkedHashMap<>();
                inlineData.put("mimeType", "image/jpeg");
                inlineData.put("data", part.getImageUrl());
                p.put("inlineData", inlineData);
            } else if ("image_base64".equals(part.getType())) {
                Map<String, Object> inlineData = new LinkedHashMap<>();
                inlineData.put("mimeType", part.getMediaType() != null ? part.getMediaType() : "image/jpeg");
                inlineData.put("data", part.getImageBase64());
                p.put("inlineData", inlineData);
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
            case SYSTEM -> "user";
            case USER -> "user";
            case ASSISTANT -> "model";
            case TOOL -> "user";
        };
    }

    private ChatResponse.Usage parseUsage(Object usageObj) {
        if (usageObj instanceof Map<?, ?> m) {
            ChatResponse.Usage usage = new ChatResponse.Usage();
            usage.setPromptTokens(getInt(m, "promptTokenCount"));
            usage.setCompletionTokens(getInt(m, "candidatesTokenCount"));
            usage.setTotalTokens(getInt(m, "totalTokenCount"));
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
