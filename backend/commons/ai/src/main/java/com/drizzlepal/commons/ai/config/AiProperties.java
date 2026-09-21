package com.drizzlepal.commons.ai.config;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * AI 模块配置（纯 POJO，由应用层绑定）。
 */
public class AiProperties {

    /** 默认 provider 名称 */
    private String defaultProvider = "openai";

    /** 各 provider 配置 */
    private Map<String, ProviderProperties> providers = new LinkedHashMap<>();

    /** 模型目录配置 */
    private Catalog catalog = new Catalog();

    public String getDefaultProvider() {
        return defaultProvider;
    }

    public void setDefaultProvider(String defaultProvider) {
        this.defaultProvider = defaultProvider;
    }

    public Map<String, ProviderProperties> getProviders() {
        return providers;
    }

    public void setProviders(Map<String, ProviderProperties> providers) {
        this.providers = providers;
    }

    public Catalog getCatalog() {
        return catalog;
    }

    public void setCatalog(Catalog catalog) {
        this.catalog = catalog;
    }

    /**
     * 模型目录配置。
     */
    public static class Catalog {

        /** 是否启用模型目录生成 */
        private boolean enabled = false;

        /** 静态目录文件输出路径 */
        private String outputPath = "ai-model-catalog.json";

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getOutputPath() {
            return outputPath;
        }

        public void setOutputPath(String outputPath) {
            this.outputPath = outputPath;
        }
    }
}
