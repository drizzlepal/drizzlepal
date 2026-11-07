package com.drizzlepal.domains.agentic.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 创建提供商命令。 */
public class CreateProviderAppDto implements ApplicationDto {

    /**
     * 提供商名称
     */
    private final String name;
    /**
     * 提供商 Base URL
     */
    private final String baseUrl;
    /**
     * API Key
     */
    private final String apiKey;
    /**
     * 默认模型
     */
    private final String defaultModel;

    /**
     * 构造创建提供商命令。
     *
     * @param name
     *        提供商名称
     * @param baseUrl
     *        Base URL
     * @param apiKey
     *        API Key
     * @param defaultModel
     *        默认模型
     */
    public CreateProviderAppDto(String name, String baseUrl, String apiKey, String defaultModel) {
        this.name = name;
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.defaultModel = defaultModel;
    }

    public String getName() {
        return name;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public String getApiKey() {
        return apiKey;
    }

    public String getDefaultModel() {
        return defaultModel;
    }
}