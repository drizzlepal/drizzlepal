package com.drizzlepal.commons.ai.model;

import java.util.ArrayList;
import java.util.List;

/**
 * 统一模型目录（聚合所有 provider 的模型列表）。
 */
public class ModelCatalog {

    /** 生成时间（ISO-8601） */
    private String generatedAt;

    /** 各 provider 下的模型列表 */
    private List<ProviderModels> providers = new ArrayList<>();

    public ModelCatalog() {}

    public String getGeneratedAt() {
        return generatedAt;
    }

    public void setGeneratedAt(String generatedAt) {
        this.generatedAt = generatedAt;
    }

    public List<ProviderModels> getProviders() {
        return providers;
    }

    public void setProviders(List<ProviderModels> providers) {
        this.providers = providers;
    }

    /**
     * 单个 provider 的模型集合。
     */
    public static class ProviderModels {

        /** Provider 名称 */
        private String name;
        /** 该 Provider 下的模型列表 */
        private List<ModelInfo> models = new ArrayList<>();

        public ProviderModels() {}

        public ProviderModels(String name, List<ModelInfo> models) {
            this.name = name;
            this.models = models;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public List<ModelInfo> getModels() {
            return models;
        }

        public void setModels(List<ModelInfo> models) {
            this.models = models;
        }
    }
}
