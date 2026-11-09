package com.drizzlepal.domains.agentic.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/** 创建提供商请求。 */
@Schema(description = "创建提供商请求")
public class ProviderCreateInfraRequest implements InfrastructureRequest {

    /** 提供商名称。 */
    @NotBlank(message = "提供商名称不能为空")
    @Schema(description = "提供商名称", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    /** 提供商基础 API 地址。 */
    @NotBlank(message = "Base URL 不能为空")
    @Schema(description = "Base URL", requiredMode = Schema.RequiredMode.REQUIRED)
    private String baseUrl;

    /** API Key。 */
    @NotBlank(message = "API Key 不能为空")
    @Schema(description = "API Key", requiredMode = Schema.RequiredMode.REQUIRED)
    private String apiKey;

    /** 默认模型名称。 */
    @Schema(description = "默认模型")
    private String defaultModel;

    /** 获取提供商名称。 */
    public String getName() {
        return name;
    }

    /** 设置提供商名称。 */
    public void setName(String name) {
        this.name = name;
    }

    /** 获取提供商基础 API 地址。 */
    public String getBaseUrl() {
        return baseUrl;
    }

    /** 设置提供商基础 API 地址。 */
    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    /** 获取API Key。 */
    public String getApiKey() {
        return apiKey;
    }

    /** 设置API Key。 */
    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    /** 获取默认模型名称。 */
    public String getDefaultModel() {
        return defaultModel;
    }

    /** 设置默认模型名称。 */
    public void setDefaultModel(String defaultModel) {
        this.defaultModel = defaultModel;
    }
}