package com.drizzlepal.domains.agentic.application.admin.result;

import com.drizzlepal.domains.common.application.result.AbstractApplicationResult;

import java.time.LocalDateTime;
import java.util.UUID;

/** 提供商结果。 */
public class ProviderResult extends AbstractApplicationResult {

    private final UUID id;
    private final String name;
    private final String baseUrl;
    private final String defaultModel;
    private final Boolean enabled;
    private final String createdBy;
    private final LocalDateTime createdAt;
    private final String updatedBy;
    private final LocalDateTime updatedAt;

    /**
     * 构造提供商查询结果。
     *
     * @param id
     *        提供商ID
     * @param name
     *        提供商名称
     * @param baseUrl
     *        Base URL
     * @param defaultModel
     *        默认模型
     * @param enabled
     *        是否启用
     * @param createdAt
     *        创建时间
     * @param updatedAt
     *        更新时间
     * @param createdBy
     *        创建人
     * @param updatedBy
     *        更新人
     */
    public ProviderResult(UUID id, String name, String baseUrl, String defaultModel, Boolean enabled,
                          String createdBy, LocalDateTime createdAt, String updatedBy, LocalDateTime updatedAt) {
        this.id = id;
        this.name = name;
        this.baseUrl = baseUrl;
        this.defaultModel = defaultModel;
        this.enabled = enabled;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
        this.updatedBy = updatedBy;
        this.updatedAt = updatedAt;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public String getDefaultModel() {
        return defaultModel;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}