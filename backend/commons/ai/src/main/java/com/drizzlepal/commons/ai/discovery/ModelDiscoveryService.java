package com.drizzlepal.commons.ai.discovery;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.drizzlepal.commons.ai.adapter.AiAdapter;
import com.drizzlepal.commons.ai.adapter.AiAdapterRegistry;
import com.drizzlepal.commons.ai.config.AiProperties;
import com.drizzlepal.commons.ai.config.ProviderProperties;
import com.drizzlepal.commons.ai.model.ModelInfo;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 模型发现服务：从 models.dev 获取模型元数据，合并各 provider 的可用模型。
 *
 * <p>
 * 优先使用 models.dev 的数据（含 contextWindow、capabilities、reasoning 等）， 如果 models.dev
 * 不可用则回退到 provider 自身的模型发现 API。
 * </p>
 */
public class ModelDiscoveryService {

    /** 日志记录器 */
    private static final Logger log = LoggerFactory.getLogger(ModelDiscoveryService.class);

    /** 适配器注册中心 */
    private final AiAdapterRegistry registry;
    /** AI 模块配置属性 */
    private final AiProperties properties;
    /** 模型注册中心 */
    private final ModelRegistry modelRegistry;

    /**
     * 构造模型发现服务。
     *
     * @param registry
     *        适配器注册中心
     * @param properties
     *        AI 模块配置
     * @param objectMapper
     *        JSON 序列化器
     */
    public ModelDiscoveryService(AiAdapterRegistry registry, AiProperties properties, ObjectMapper objectMapper) {
        this.registry = registry;
        this.properties = properties;
        this.modelRegistry = new ModelRegistry(objectMapper);
    }

    /**
     * 初始化：从 models.dev 刷新模型数据。
     */
    public void init() {
        modelRegistry.refresh();
    }

    /**
     * 查询所有已启用 provider 的模型列表（仅 tool_call 模型）。
     *
     * @return 按 provider 分组的模型列表
     */
    public List<ModelInfo> discoverAll() {
        List<ModelInfo> allModels = new ArrayList<>();

        // 1. 从 models.dev 获取
        for (Map.Entry<String, ProviderProperties> entry : properties.getProviders().entrySet()) {
            ProviderProperties provider = entry.getValue();
            if (!provider.isEnabled()) {
                continue;
            }
            String providerName = entry.getKey();
            List<ModelInfo> models = modelRegistry.getModelsByProvider(providerName);
            if (!models.isEmpty()) {
                // 用配置的 provider 名称覆盖
                for (ModelInfo model : models) {
                    model.setProvider(providerName);
                }
                allModels.addAll(models);
                log.debug("provider={} 从 models.dev 获取 {} 个模型", providerName, models.size());
            } else {
                // 2. 回退到 provider 自身 API
                allModels.addAll(discoverFromProviderApi(providerName, provider));
            }
        }

        return allModels;
    }

    /**
     * 查询单个 provider 的模型列表。
     */
    public List<ModelInfo> discoverProvider(String providerName) {
        ProviderProperties provider = properties.getProviders().get(providerName);
        if (provider == null || !provider.isEnabled()) {
            return List.of();
        }

        List<ModelInfo> models = modelRegistry.getModelsByProvider(providerName);
        if (!models.isEmpty()) {
            for (ModelInfo model : models) {
                model.setProvider(providerName);
            }
            return models;
        }

        return discoverFromProviderApi(providerName, provider);
    }

    /**
     * 根据完整模型 ID 获取模型信息。
     */
    public ModelInfo getModel(String fullModelId) {
        return modelRegistry.getModel(fullModelId);
    }

    /**
     * 通过 provider 自身 API 发现模型（回退方案）。
     */
    private List<ModelInfo> discoverFromProviderApi(String providerName, ProviderProperties provider) {
        AiAdapter adapter = registry.resolve(provider.getType());
        if (adapter == null) {
            log.warn("未找到 provider type={} 的适配器，跳过模型发现", provider.getType());
            return List.of();
        }
        try {
            List<ModelInfo> models = adapter.listModels(provider.getBaseUrl(), provider.getApiKey());
            for (ModelInfo model : models) {
                model.setProvider(providerName);
            }
            log.info("provider={} 从 API 发现 {} 个模型", providerName, models.size());
            return models;
        } catch (Exception e) {
            log.warn("provider={} 模型发现失败: {}", providerName, e.getMessage());
            return List.of();
        }
    }
}
