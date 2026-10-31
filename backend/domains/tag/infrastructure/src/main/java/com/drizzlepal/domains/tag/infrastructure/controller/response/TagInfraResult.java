package com.drizzlepal.domains.tag.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.time.LocalDateTime;
import java.util.List;

public class TagInfraResult implements InfrastructureResponse {

    private final String id;
    private final String name;
    private final String slug;
    private final List<String> categoryIds;
    private final String color;
    private final String description;
    private final List<String> aliases;
    private final int usageCount;
    private final String createdBy;
    private final String updatedBy;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;
    private final boolean builtIn;

    /**
     * 构造标签响应。
     *
     * @param id
     *        标签ID
     * @param name
     *        标签名称
     * @param slug
     *        URL 友好标识
     * @param categoryIds
     *        所属类别ID列表
     * @param color
     *        标签颜色
     * @param description
     *        描述
     * @param aliases
     *        别名列表
     * @param usageCount
     *        使用次数
     * @param createdBy
     *        创建人
     * @param updatedBy
     *        更新人
     * @param createdAt
     *        创建时间
     * @param updatedAt
     *        更新时间
     * @param builtIn
     *        是否系统内置
     */
    public TagInfraResult(String id, String name, String slug, List<String> categoryIds, String color,
            String description, List<String> aliases, int usageCount, String createdBy, String updatedBy,
            LocalDateTime createdAt, LocalDateTime updatedAt, boolean builtIn) {
        this.id = id;
        this.name = name;
        this.slug = slug;
        this.categoryIds = categoryIds == null ? List.of() : List.copyOf(categoryIds);
        this.color = color;
        this.description = description;
        this.aliases = aliases == null ? List.of() : List.copyOf(aliases);
        this.usageCount = usageCount;
        this.createdBy = createdBy;
        this.updatedBy = updatedBy;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.builtIn = builtIn;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getSlug() {
        return slug;
    }

    public List<String> getCategoryIds() {
        return categoryIds;
    }

    public String getColor() {
        return color;
    }

    public String getDescription() {
        return description;
    }

    public List<String> getAliases() {
        return aliases;
    }

    public int getUsageCount() {
        return usageCount;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public boolean isBuiltIn() {
        return builtIn;
    }

}
