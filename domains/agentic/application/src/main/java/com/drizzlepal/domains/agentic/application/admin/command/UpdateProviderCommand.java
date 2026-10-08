package com.drizzlepal.domains.agentic.application.admin.command;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

/** 更新提供商命令。 */
public class UpdateProviderCommand extends AbstractApplicationCommand {

    private final String id;
    private final String name;
    private final String baseUrl;
    private final String apiKey;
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
    public UpdateProviderCommand(String id, String name, String baseUrl, String apiKey, String defaultModel) {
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