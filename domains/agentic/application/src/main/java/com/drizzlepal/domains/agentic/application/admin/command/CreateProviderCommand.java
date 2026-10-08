package com.drizzlepal.domains.agentic.application.admin.command;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

/** 创建提供商命令。 */
public class CreateProviderCommand extends AbstractApplicationCommand {

    private final String name;
    private final String baseUrl;
    private final String apiKey;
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
    public CreateProviderCommand(String name, String baseUrl, String apiKey, String defaultModel) {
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