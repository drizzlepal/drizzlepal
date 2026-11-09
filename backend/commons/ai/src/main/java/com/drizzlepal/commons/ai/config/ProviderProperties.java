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

    /** 构造空 provider 配置。 */
    public ProviderProperties() {}

    /**
     * 获取 provider 名称。
     *
     * @return provider 名称
     */
    public String getName() {
        return name;
    }

    /**
     * 设置 provider 名称。
     *
     * @param name provider 名称
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * 获取 provider 类型。
     *
     * @return provider 类型
     */
    public String getType() {
        return type;
    }

    /**
     * 设置 provider 类型。
     *
     * @param type provider 类型
     */
    public void setType(String type) {
        this.type = type;
    }

    /**
     * 获取 API 基础地址。
     *
     * @return API 基础地址
     */
    public String getBaseUrl() {
        return baseUrl;
    }

    /**
     * 设置 API 基础地址。
     *
     * @param baseUrl API 基础地址
     */
    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    /**
     * 获取 API Key。
     *
     * @return API Key
     */
    public String getApiKey() {
        return apiKey;
    }

    /**
     * 设置 API Key。
     *
     * @param apiKey API Key
     */
    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    /**
     * 获取自定义适配器类全限定名。
     *
     * @return 自定义适配器类全限定名
     */
    public String getAdapterClass() {
        return adapterClass;
    }

    /**
     * 设置自定义适配器类全限定名。
     *
     * @param adapterClass 自定义适配器类全限定名
     */
    public void setAdapterClass(String adapterClass) {
        this.adapterClass = adapterClass;
    }

    /**
     * 是否启用。
     *
     * @return 是否启用
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * 设置是否启用。
     *
     * @param enabled 是否启用
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
