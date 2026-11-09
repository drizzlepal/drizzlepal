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

    /**
     * 获取默认 provider 名称。
     *
     * @return 默认 provider 名称
     */
    public String getDefaultProvider() {
        return defaultProvider;
    }

    /**
     * 设置默认 provider 名称。
     *
     * @param defaultProvider 默认 provider 名称
     */
    public void setDefaultProvider(String defaultProvider) {
        this.defaultProvider = defaultProvider;
    }

    /**
     * 获取各 provider 配置。
     *
     * @return 各 provider 配置
     */
    public Map<String, ProviderProperties> getProviders() {
        return providers;
    }

    /**
     * 设置各 provider 配置。
     *
     * @param providers 各 provider 配置
     */
    public void setProviders(Map<String, ProviderProperties> providers) {
        this.providers = providers;
    }

    /**
     * 获取模型目录配置。
     *
     * @return 模型目录配置
     */
    public Catalog getCatalog() {
        return catalog;
    }

    /**
     * 设置模型目录配置。
     *
     * @param catalog 模型目录配置
     */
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

        /**
         * 是否启用模型目录生成。
         *
         * @return 是否启用
         */
        public boolean isEnabled() {
            return enabled;
        }

        /**
         * 设置是否启用模型目录生成。
         *
         * @param enabled 是否启用
         */
        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        /**
         * 获取静态目录文件输出路径。
         *
         * @return 输出路径
         */
        public String getOutputPath() {
            return outputPath;
        }

        /**
         * 设置静态目录文件输出路径。
         *
         * @param outputPath 输出路径
         */
        public void setOutputPath(String outputPath) {
            this.outputPath = outputPath;
        }
    }
}
