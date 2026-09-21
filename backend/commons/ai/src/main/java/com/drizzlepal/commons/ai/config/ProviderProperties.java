package com.drizzlepal.commons.ai.config;

/**
 * 单个 provider 配置。
 */
public class ProviderProperties {

    /** provider 名称（map key） */
    private String name;

    /** provider 类型（openai / anthropic / google / 自定义字符串） */
    private String type = "openai";

    /** API 基础地址 */
    private String baseUrl = "";

    /** API Key */
    private String apiKey = "";

    /** 自定义适配器类全限定名（可选） */
    private String adapterClass;

    /** 是否启用 */
    private boolean enabled = true;

    public ProviderProperties() {}

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getAdapterClass() {
        return adapterClass;
    }

    public void setAdapterClass(String adapterClass) {
        this.adapterClass = adapterClass;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
