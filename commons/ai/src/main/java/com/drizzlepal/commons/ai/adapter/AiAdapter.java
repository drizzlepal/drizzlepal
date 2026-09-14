package com.drizzlepal.commons.ai.adapter;

import java.util.Map;

import com.drizzlepal.commons.ai.model.ChatChunk;
import com.drizzlepal.commons.ai.model.ChatRequest;
import com.drizzlepal.commons.ai.model.ChatResponse;
import com.drizzlepal.commons.ai.model.ModelInfo;

/**
 * LLM provider 适配器 SPI。
 *
 * <p>
 * 每个 provider 类型对应一个 {@code AiAdapter} 实现。
 * 内置适配器：{@link OpenAiAdapter}、{@link AnthropicAdapter}、{@link GeminiAdapter}。
 * 自定义适配器只需实现此接口并注册为 Spring Bean 或通过
 * {@link AiAdapterRegistry#register(AiAdapter)} 注册。
 * </p>
 */
public interface AiAdapter {

    /**
     * 此适配器能否处理指定的 provider 类型字符串。
     *
     * @param providerType
     *        配置中的 type 字段（小写）
     * @return true 则由本适配器处理
     */
    boolean supports(String providerType);

    /**
     * 构造 provider 专用请求 URL。
     *
     * @param baseUrl
     *        provider 配置的 base-url
     * @param model
     *        模型 ID
     * @return 完整请求 URL
     */
    String buildUrl(String baseUrl, String model);

    /**
     * 构造请求头（含鉴权）。
     *
     * @param apiKey
     *        provider 配置的 api-key
     * @return 请求头（不可变）
     */
    Map<String, String> buildHeaders(String apiKey);

    /**
     * 将统一请求转换为 provider 专用请求体。
     *
     * @param request
     *        统一请求
     * @return provider 专用 JSON 结构（Map）
     */
    Map<String, Object> buildRequestBody(ChatRequest request);

    /**
     * 解析 provider 非流式响应。
     *
     * @param raw
     *        HTTP 响应体（已反序列化为 Map）
     * @param model
     *        请求时的模型 ID
     * @return 统一响应
     */
    ChatResponse parseResponse(Map<String, Object> raw, String model);

    /**
     * 解析单条 SSE chunk。
     *
     * @param sseData
     *        SSE data 行内容（去掉 "data: " 前缀后）
     * @param model
     *        请求时的模型 ID
     * @return 解析后的 chunk；返回 null 表示流结束
     */
    ChatChunk parseChunk(String sseData, String model);

    /**
     * 获取 provider 的模型列表（用于模型发现）。
     *
     * <p>
     * 不支持发现的适配器可返回空列表。
     * </p>
     *
     * @param baseUrl
     *        provider base-url
     * @param apiKey
     *        provider api-key
     * @return 模型列表
     */
    default java.util.List<ModelInfo> listModels(String baseUrl, String apiKey) {
        return java.util.Collections.emptyList();
    }
}
