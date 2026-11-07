package com.drizzlepal.commons.ai.client;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

import com.drizzlepal.commons.ai.adapter.AiAdapter;
import com.drizzlepal.commons.ai.adapter.AiAdapterRegistry;
import com.drizzlepal.commons.ai.config.AiProperties;
import com.drizzlepal.commons.ai.config.ProviderProperties;
import com.drizzlepal.commons.ai.model.ChatRequest;
import com.drizzlepal.commons.ai.model.ChatResponse;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 统一 AI 聊天客户端（纯 Java，不依赖 Spring）。
 *
 * <p>
 * 用法：
 * 
 * <pre>
 * AiProperties props = new AiProperties();
 * props.getProviders().put("openai", providerProps);
 *
 * AiClient client = new AiClient(registry, props, objectMapper);
 *
 * // 非流式
 * ChatRequest req = new ChatRequest();
 * req.setProvider("openai");
 * req.setModel("gpt-4o");
 * req.setMessages(List.of(new ChatMessage(ChatRole.USER, "你好")));
 * ChatResponse resp = client.chat(req);
 *
 * // 流式
 * req.setStream(true);
 * client.stream(req, new StreamListener() {
 *     public void onChunk(String delta, ChatChunk chunk) { ... }
 *     public void onComplete() { ... }
 *     public void onError(Throwable t) { ... }
 * });
 * </pre>
 * </p>
 */
public class AiClient {

    /** 日志记录器 */
    private static final Logger log = LoggerFactory.getLogger(AiClient.class);
    /** Jackson 通用 Map 类型引用，用于反序列化 provider 原始响应 */
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    /** JDK HTTP 客户端 */
    private final HttpClient httpClient;
    /** 适配器注册中心 */
    private final AiAdapterRegistry registry;
    /** AI 模块配置属性 */
    private final AiProperties properties;
    /** JSON 序列化/反序列化工具 */
    private final ObjectMapper objectMapper;

    /**
     * 构造统一 AI 聊天客户端。
     *
     * @param registry
     *        适配器注册中心
     * @param properties
     *        AI 模块配置
     * @param objectMapper
     *        JSON 序列化器
     */
    public AiClient(AiAdapterRegistry registry, AiProperties properties, ObjectMapper objectMapper) {
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(30)).build();
        this.registry = registry;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    /**
     * 非流式聊天。
     *
     * @param request
     *        统一请求
     * @return 统一响应
     */
    public ChatResponse chat(ChatRequest request) {
        ProviderProperties provider = resolveProvider(request.getProvider());
        AiAdapter adapter = resolveAdapter(provider);

        String url = adapter.buildUrl(provider.getBaseUrl(), request.getModel());
        Map<String, String> headers = adapter.buildHeaders(provider.getApiKey());
        Map<String, Object> body = adapter.buildRequestBody(request);

        log.debug("AI chat request provider={} model={} url={}", provider.getName(), request.getModel(), url);

        try {
            String json = objectMapper.writeValueAsString(body);

            HttpRequest.Builder reqBuilder = HttpRequest.newBuilder().uri(URI.create(url))
                    .timeout(Duration.ofSeconds(120)).header("Content-Type", "application/json");
            headers.forEach(reqBuilder::header);
            reqBuilder.POST(HttpRequest.BodyPublishers.ofString(json));

            HttpResponse<String> resp = httpClient.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofString());

            if (resp.statusCode() >= 400) {
                throw new RuntimeException("AI 请求失败 status=" + resp.statusCode() + " body=" + resp.body());
            }

            Map<String, Object> raw = objectMapper.readValue(resp.body(), MAP_TYPE);
            return adapter.parseResponse(raw, request.getModel());
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("AI 请求异常: " + e.getMessage(), e);
        }
    }

    /**
     * 流式聊天。
     *
     * @param request
     *        统一请求（stream 字段会被强制设为 true）
     * @param listener
     *        流式回调
     */
    public void stream(ChatRequest request, StreamListener listener) {
        ProviderProperties provider = resolveProvider(request.getProvider());
        AiAdapter adapter = resolveAdapter(provider);

        String url = adapter.buildUrl(provider.getBaseUrl(), request.getModel());
        Map<String, String> headers = adapter.buildHeaders(provider.getApiKey());
        request.setStream(true);
        Map<String, Object> body = adapter.buildRequestBody(request);

        log.debug("AI stream request provider={} model={} url={}", provider.getName(), request.getModel(), url);

        try {
            String json = objectMapper.writeValueAsString(body);

            HttpRequest.Builder reqBuilder = HttpRequest.newBuilder().uri(URI.create(url))
                    .timeout(Duration.ofSeconds(300)).header("Content-Type", "application/json")
                    .header("Accept", "text/event-stream");
            headers.forEach(reqBuilder::header);
            reqBuilder.POST(HttpRequest.BodyPublishers.ofString(json));

            HttpResponse<InputStream> resp = httpClient.send(reqBuilder.build(),
                    HttpResponse.BodyHandlers.ofInputStream());

            if (resp.statusCode() >= 400) {
                String errorBody = new String(resp.body().readAllBytes(), StandardCharsets.UTF_8);
                listener.onError(new RuntimeException("AI 流式请求失败 status=" + resp.statusCode() + " body=" + errorBody));
                return;
            }

            processSseStream(resp.body(), adapter, request.getModel(), listener);
        } catch (Exception e) {
            listener.onError(e);
        }
    }

    private void processSseStream(InputStream inputStream, AiAdapter adapter, String model, StreamListener listener) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {

            StringBuilder dataBuffer = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty()) {
                    // 空行 = 事件分隔
                    if (dataBuffer.length() > 0) {
                        String sseData = dataBuffer.toString().trim();
                        dataBuffer.setLength(0);

                        com.drizzlepal.commons.ai.model.ChatChunk chunk = adapter.parseChunk(sseData, model);
                        if (chunk == null) {
                            // 流结束
                            listener.onComplete();
                            return;
                        }
                        if (chunk.getDelta() != null) {
                            listener.onChunk(chunk.getDelta(), chunk);
                        }
                        if (chunk.isDone()) {
                            listener.onComplete();
                            return;
                        }
                    }
                } else if (line.startsWith("data:")) {
                    dataBuffer.append(line.substring(5).trim());
                } else if (line.startsWith("event:")) {
                    // event 行，忽略（adapter 内部处理）
                }
            }

            // 处理缓冲区中剩余数据
            if (dataBuffer.length() > 0) {
                com.drizzlepal.commons.ai.model.ChatChunk chunk = adapter.parseChunk(dataBuffer.toString().trim(),
                        model);
                if (chunk != null && chunk.getDelta() != null) {
                    listener.onChunk(chunk.getDelta(), chunk);
                }
            }
            listener.onComplete();
        } catch (Exception e) {
            listener.onError(e);
        }
    }

    private ProviderProperties resolveProvider(String providerName) {
        String name = providerName != null ? providerName : properties.getDefaultProvider();
        ProviderProperties provider = properties.getProviders().get(name);
        if (provider == null) {
            throw new IllegalArgumentException("未找到 provider 配置: " + name);
        }
        return provider;
    }

    private AiAdapter resolveAdapter(ProviderProperties provider) {
        AiAdapter adapter = registry.resolve(provider.getType());
        if (adapter == null) {
            throw new IllegalStateException("未找到 provider type=" + provider.getType() + " 的适配器");
        }
        return adapter;
    }
}
