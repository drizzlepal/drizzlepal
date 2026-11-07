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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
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

    public String getDefaultModel() {
        return defaultModel;
    }

    public void setDefaultModel(String defaultModel) {
        this.defaultModel = defaultModel;
    }
}