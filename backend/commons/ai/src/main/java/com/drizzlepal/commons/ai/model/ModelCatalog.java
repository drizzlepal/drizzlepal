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

    /** 构造空模型目录。 */
    public ModelCatalog() {}

    /** 获取生成时间。 */
    public String getGeneratedAt() {
        return generatedAt;
    }

    /** 设置生成时间。 */
    public void setGeneratedAt(String generatedAt) {
        this.generatedAt = generatedAt;
    }

    /** 获取各 provider 下的模型列表。 */
    public List<ProviderModels> getProviders() {
        return providers;
    }

    /** 设置各 provider 下的模型列表。 */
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

        /** 构造空 ProviderModels。 */
        public ProviderModels() {}

        /**
         * 构造指定 provider 的模型集合。
         *
         * @param name   Provider 名称
         * @param models 模型列表
         */
        public ProviderModels(String name, List<ModelInfo> models) {
            this.name = name;
            this.models = models;
        }

        /** 获取 Provider 名称。 */
        public String getName() {
            return name;
        }

        /** 设置 Provider 名称。 */
        public void setName(String name) {
            this.name = name;
        }

        /** 获取模型列表。 */
        public List<ModelInfo> getModels() {
            return models;
        }

        /** 设置模型列表。 */
        public void setModels(List<ModelInfo> models) {
            this.models = models;
        }
    }
}
