package com.drizzlepal.commons.ai.discovery;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.drizzlepal.commons.ai.model.ModelInfo;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 模型注册中心：从 models.dev 获取所有模型元数据，按 provider 过滤，只保留支持 tool_call 的模型。
 *
 * <p>
 * 用法：
 * 
 * <pre>
 * ModelRegistry registry = new ModelRegistry();
 * registry.refresh(); // 从 models.dev 拉取
 * List&lt;ModelInfo&gt; models = registry.getModelsByProvider("openai");
 * ModelInfo model = registry.getModel("openai/gpt-4o");
 * </pre>
 * </p>
 */
public class ModelRegistry {

    /** 日志记录器 */
    private static final Logger log = LoggerFactory.getLogger(ModelRegistry.class);
    /** models.dev 元数据接口地址 */
    private static final String MODELS_DEV_API = "https://models.dev/api.json";

    /** JSON 序列化器 */
    private final ObjectMapper objectMapper;
    /** HTTP 客户端（用于调用 models.dev 接口） */
    private final java.net.http.HttpClient httpClient;

    /** provider ID -> (model ID -> LlmModel) */
    private final Map<String, Map<String, LlmModel>> providerModels = new LinkedHashMap<>();

    /**
     * 构造模型注册表。
     *
     * @param objectMapper JSON 对象映射器
     */
    public ModelRegistry(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = java.net.http.HttpClient.newHttpClient();
    }

    /**
     * 从 models.dev 刷新模型数据。
     */
    public synchronized void refresh() {
        try {
            java.net.http.HttpRequest req = java.net.http.HttpRequest.newBuilder()
                    .uri(java.net.URI.create(MODELS_DEV_API)).timeout(java.time.Duration.ofSeconds(30))
                    .header("Accept", "application/json").GET().build();

            java.net.http.HttpResponse<String> resp = httpClient.send(req,
                    java.net.http.HttpResponse.BodyHandlers.ofString());

            TypeReference<Map<String, LlmProvider>> typeRef = new TypeReference<>() {
            };
            Map<String, LlmProvider> providers = objectMapper.readValue(resp.body(), typeRef);

            providerModels.clear();
            int totalModels = 0;
            int toolCallModels = 0;

            for (Map.Entry<String, LlmProvider> entry : providers.entrySet()) {
                LlmProvider provider = entry.getValue();
                if (provider.getModels() == null || provider.getModels().isEmpty()) {
                    continue;
                }
                Map<String, LlmModel> filtered = new LinkedHashMap<>();
                for (Map.Entry<String, LlmModel> modelEntry : provider.getModels().entrySet()) {
                    LlmModel model = modelEntry.getValue();
                    totalModels++;
                    // 只保留支持 tool_call 的模型
                    if (model.isToolCall()) {
                        filtered.put(modelEntry.getKey(), model);
                        toolCallModels++;
                    }
                }
                if (!filtered.isEmpty()) {
                    providerModels.put(provider.getId(), filtered);
                }
            }

            log.info("models.dev 模型刷新完成：{} 个 provider，{} / {} 个模型（仅 tool_call）", providerModels.size(), toolCallModels,
                    totalModels);
        } catch (Exception e) {
            log.error("models.dev 模型刷新失败", e);
        }
    }

    /**
     * 获取指定 provider 的所有模型（已过滤 tool_call）。
     */
    public List<ModelInfo> getModelsByProvider(String providerId) {
        Map<String, LlmModel> models = providerModels.get(providerId);
        if (models == null) {
            return List.of();
        }
        List<ModelInfo> result = new ArrayList<>();
        for (LlmModel model : models.values()) {
            result.add(toModelInfo(providerId, model));
        }
        return result;
    }

    /**
     * 获取所有 provider 的所有模型。
     */
    public List<ModelInfo> getAllModels() {
        List<ModelInfo> result = new ArrayList<>();
        for (Map.Entry<String, Map<String, LlmModel>> entry : providerModels.entrySet()) {
            for (LlmModel model : entry.getValue().values()) {
                result.add(toModelInfo(entry.getKey(), model));
            }
        }
        return result;
    }

    /**
     * 根据完整模型 ID（如 openai/gpt-4o）获取模型信息。
     */
    public ModelInfo getModel(String fullModelId) {
        int slash = fullModelId.indexOf('/');
        if (slash < 0) {
            return null;
        }
        String providerId = fullModelId.substring(0, slash);
        String modelId = fullModelId.substring(slash + 1);
        Map<String, LlmModel> models = providerModels.get(providerId);
        if (models == null) {
            return null;
        }
        LlmModel model = models.get(modelId);
        if (model == null) {
            return null;
        }
        return toModelInfo(providerId, model);
    }

    /**
     * 获取所有已加载的 provider ID。
     */
    public java.util.Set<String> getProviderIds() {
        return providerModels.keySet();
    }

    private ModelInfo toModelInfo(String providerId, LlmModel model) {
        ModelInfo info = new ModelInfo(providerId, model.getId());
        info.setDisplayName(model.getName());
        info.setOwnedBy(providerId);

        if (model.getLimit() != null) {
            info.setContextWindow((int) model.getLimit().getContext());
            info.setMaxOutputTokens((int) model.getLimit().getOutput());
        }

        // 构建能力标签
        List<String> capabilities = new ArrayList<>();
        if (model.isToolCall()) {
            capabilities.add("tool_call");
        }
        if (model.isReasoning()) {
            capabilities.add("reasoning");
        }
        if (model.isAttachment()) {
            capabilities.add("vision");
        }
        if (model.isStructuredOutput()) {
            capabilities.add("structured_output");
        }
        if (model.getModalities() != null && model.getModalities().getInput() != null) {
            for (String modality : model.getModalities().getInput()) {
                if (!"text".equals(modality) && !capabilities.contains(modality)) {
                    capabilities.add(modality);
                }
            }
        }
        info.setCapabilities(capabilities);

        // 推理选项
        if (model.getReasoningOptions() != null && !model.getReasoningOptions().isEmpty()) {
            List<String> reasoningTypes = new ArrayList<>();
            for (LlmModel.ReasoningOption opt : model.getReasoningOptions()) {
                reasoningTypes.add(opt.getType());
            }
            info.setReasoningTypes(reasoningTypes);
        }

        // 知识截止
        info.setKnowledgeCutoff(model.getKnowledge());

        return info;
    }
}
