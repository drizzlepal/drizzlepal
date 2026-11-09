package com.drizzlepal.domains.agentic.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.UUID;

/** 提供商响应。 */
@Schema(description = "提供商响应")
public class ProviderInfraResult implements InfrastructureResponse {

    /** 提供商ID。 */
    @Schema(description = "提供商ID")
    private UUID id;

    /** 提供商名称。 */
    @Schema(description = "提供商名称")
    private String name;

    /** 提供商基础 API 地址。 */
    @Schema(description = "Base URL")
    private String baseUrl;

    /** 默认模型名称。 */
    @Schema(description = "默认模型")
    private String defaultModel;

    /** 是否启用。 */
    @Schema(description = "是否启用")
    private Boolean enabled;

    /** 创建人。 */
    @Schema(description = "创建人")
    private String createdBy;

    /** 创建时间。 */
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    /** 更新人。 */
    @Schema(description = "更新人")
    private String updatedBy;

    /** 更新时间。 */
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;

    /** 获取提供商ID。 */
    public UUID getId() {
        return id;
    }

    /** 设置提供商ID。 */
    public void setId(UUID id) {
        this.id = id;
    }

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

    /** 获取默认模型名称。 */
    public String getDefaultModel() {
        return defaultModel;
    }

    /** 设置默认模型名称。 */
    public void setDefaultModel(String defaultModel) {
        this.defaultModel = defaultModel;
    }

    /** 获取是否启用。 */
    public Boolean getEnabled() {
        return enabled;
    }

    /** 设置是否启用。 */
    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    /** 获取创建人。 */
    public String getCreatedBy() {
        return createdBy;
    }

    /** 设置创建人。 */
    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 设置创建时间。 */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    /** 获取更新人。 */
    public String getUpdatedBy() {
        return updatedBy;
    }

    /** 设置更新人。 */
    public void setUpdatedBy(String updatedBy) {
        this.updatedBy = updatedBy;
    }

    /** 获取更新时间。 */
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    /** 设置更新时间。 */
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}