package com.drizzlepal.domains.agentic.application.dto;

import java.time.LocalDateTime;
import java.util.UUID;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 提供商结果。 */
public class ProviderAppDto implements ApplicationDto {

    /**
     * 提供商ID
     */
    private final UUID id;
    /**
     * 提供商名称
     */
    private final String name;
    /**
     * 提供商 Base URL
     */
    private final String baseUrl;
    /**
     * 默认模型
     */
    private final String defaultModel;
    /**
     * 是否启用
     */
    private final Boolean enabled;
    /**
     * 创建人
     */
    private final String createdBy;
    /**
     * 创建时间
     */
    private final LocalDateTime createdAt;
    /**
     * 更新人
     */
    private final String updatedBy;
    /**
     * 更新时间
     */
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
    public ProviderAppDto(UUID id, String name, String baseUrl, String defaultModel, Boolean enabled, String createdBy,
            LocalDateTime createdAt, String updatedBy, LocalDateTime updatedAt) {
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

    /** 获取提供商ID。 */
    public UUID getId() {
        return id;
    }

    /** 获取提供商名称。 */
    public String getName() {
        return name;
    }

    /** 获取提供商 Base URL。 */
    public String getBaseUrl() {
        return baseUrl;
    }

    /** 获取默认模型。 */
    public String getDefaultModel() {
        return defaultModel;
    }

    /** 是否启用。 */
    public Boolean getEnabled() {
        return enabled;
    }

    /** 获取创建人。 */
    public String getCreatedBy() {
        return createdBy;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 获取更新人。 */
    public String getUpdatedBy() {
        return updatedBy;
    }

    /** 获取更新时间。 */
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}