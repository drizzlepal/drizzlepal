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
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Anthropic Messages API 适配器。
 *
 * <p>
 * API 文档：https://docs.anthropic.com/en/api/messages
 * </p>
 */
public class AnthropicAdapter implements AiAdapter {

    private static final Logger log = LoggerFactory.getLogger(AnthropicAdapter.class);
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final ObjectMapper objectMapper;

    public AnthropicAdapter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean supports(String providerType) {
        return "anthropic".equals(providerType);
    }

    @Override
    public String buildUrl(String baseUrl, String model) {
        return baseUrl.replaceAll("/+$", "") + "/v1/messages";
    }

    @Override
    public Map<String, String> buildHeaders(String apiKey) {
        return Map.of("x-api-key", apiKey, "anthropic-version", "2023-06-01", "Content-Type", "application/json");
    }

    @Override
    public Map<String, Object> buildRequestBody(ChatRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", request.getModel());
        body.put("max_tokens", request.getMaxTokens() != null ? request.getMaxTokens() : 4096);
        body.put("stream", request.isStream());

        // 区分 system 和 user/assistant messages
        List<Map<String, Object>> messages = new ArrayList<>();
        List<String> systemPrompts = new ArrayList<>();
        for (ChatMessage msg : request.getMessages()) {
            if (msg.getRole() == ChatRole.SYSTEM) {
                systemPrompts.add(msg.getContent());
            } else {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("role", mapRole(msg.getRole()));
                // 支持多模态 content
                if (msg.getContentParts() != null && !msg.getContentParts().isEmpty()) {
                    m.put("content", toAnthropicContent(msg.getContentParts()));
                } else {
                    m.put("content", msg.getContent());
                }
                messages.add(m);
            }
        }
        body.put("messages", messages);
        if (!systemPrompts.isEmpty()) {
            body.put("system", String.join("\n\n", systemPrompts));
        }

        if (request.getTemperature() != null) {
            body.put("temperature", request.getTemperature());
        }
        if (request.getTopP() != null) {
            body.put("top_p", request.getTopP());
        }
        if (request.getStop() != null && !request.getStop().isEmpty()) {
            body.put("stop_sequences", request.getStop());
        }
        // reasoning: Claude extended thinking
        if (Boolean.TRUE.equals(request.getEnableThinking())) {
            Map<String, Object> thinking = new LinkedHashMap<>();
            thinking.put("enabled", true);
            if (request.getThinkingBudget() != null) {
                thinking.put("budget_tokens", request.getThinkingBudget());
            }
            body.put("thinking", thinking);
        }
        if (request.getExtra() != null) {
            body.putAll(request.getExtra());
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

        // content blocks: 提取 text 和 thinking
        Object content = raw.get("content");
        if (content instanceof List<?> list) {
            StringBuilder textBuilder = new StringBuilder();
            StringBuilder thinkingBuilder = new StringBuilder();
            for (Object item : list) {
                if (item instanceof Map<?, ?> block) {
                    String type = block.get("type") != null ? block.get("type").toString() : null;
                    if ("text".equals(type)) {
                        textBuilder.append(block.get("text"));
                    } else if ("thinking".equals(type)) {
                        thinkingBuilder.append(block.get("thinking"));
                    }
                }
            }
            resp.setContent(textBuilder.length() > 0 ? textBuilder.toString() : null);
            resp.setReasoningContent(thinkingBuilder.length() > 0 ? thinkingBuilder.toString() : null);
        }

        resp.setFinishReason(getString(raw, "stop_reason"));
        resp.setUsage(parseUsage(raw.get("usage")));
        return resp;
    }

    @Override
    @SuppressWarnings("unchecked")
    public ChatChunk parseChunk(String sseData, String model) {
        try {
            Map<String, Object> map = objectMapper.readValue(sseData, MAP_TYPE);
            String type = getString(map, "type");

            ChatChunk chunk = new ChatChunk();
            Object message = map.get("message");
            if (message instanceof Map<?, ?> msg) {
                chunk.setId(getString(msg, "id"));
            }

            if ("content_block_delta".equals(type)) {
                Object delta = map.get("delta");
                if (delta instanceof Map<?, ?> d) {
                    String deltaType = d.get("type") != null ? d.get("type").toString() : null;
                    if ("text_delta".equals(deltaType)) {
                        chunk.setDelta(d.get("text") != null ? d.get("text").toString() : "");
                    } else if ("thinking_delta".equals(deltaType)) {
                        chunk.setReasoningDelta(d.get("thinking") != null ? d.get("thinking").toString() : "");
                    }
                }
            } else if ("message_delta".equals(type)) {
                Object delta = map.get("delta");
                if (delta instanceof Map<?, ?> d) {
                    chunk.setFinishReason(d.get("stop_reason") != null ? d.get("stop_reason").toString() : null);
                }
                chunk.setUsage(parseUsage(map.get("usage")));
                chunk.setDone(chunk.getFinishReason() != null);
            } else if ("message_stop".equals(type)) {
                chunk.setDone(true);
            }

            return chunk;
        } catch (Exception e) {
            log.warn("Anthropic SSE chunk 解析失败: {}", sseData, e);
            return null;
        }
    }

    private List<Map<String, Object>> toAnthropicContent(List<ChatMessage.ContentPart> parts) {
        List<Map<String, Object>> result = new ArrayList<>(parts.size());
        for (ChatMessage.ContentPart part : parts) {
            Map<String, Object> p = new LinkedHashMap<>();
            if ("text".equals(part.getType())) {
                p.put("type", "text");
                p.put("text", part.getText());
            } else if ("image_url".equals(part.getType())) {
                p.put("type", "image");
                Map<String, Object> source = new LinkedHashMap<>();
                source.put("type", "url");
                source.put("url", part.getImageUrl());
                p.put("source", source);
            } else if ("image_base64".equals(part.getType())) {
                p.put("type", "image");
                Map<String, Object> source = new LinkedHashMap<>();
                source.put("type", "base64");
                source.put("media_type", part.getMediaType() != null ? part.getMediaType() : "image/jpeg");
                source.put("data", part.getImageBase64());
                p.put("source", source);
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
            case ASSISTANT -> "assistant";
            case TOOL -> "user";
        };
    }

    private ChatResponse.Usage parseUsage(Object usageObj) {
        if (usageObj instanceof Map<?, ?> m) {
            ChatResponse.Usage usage = new ChatResponse.Usage();
            usage.setPromptTokens(getInt(m, "input_tokens"));
            usage.setCompletionTokens(getInt(m, "output_tokens"));
            usage.setTotalTokens(usage.getPromptTokens() + usage.getCompletionTokens());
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
