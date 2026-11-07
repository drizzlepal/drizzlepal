package com.drizzlepal.domains.agentic.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 更新提供商命令。 */
public class UpdateProviderAppDto implements ApplicationDto {

    /**
     * 提供商ID
     */
    private final String id;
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
     * 构造更新提供商命令。
     *
     * @param id
     *        提供商ID
     * @param name
     *        提供商名称
     * @param baseUrl
     *        Base URL
     * @param apiKey
     *        API Key
     * @param defaultModel
     *        默认模型
     */
    public UpdateProviderAppDto(String id, String name, String baseUrl, String apiKey, String defaultModel) {
        this.id = id;
        this.name = name;
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.defaultModel = defaultModel;
    }

    public String getId() {
        return id;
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