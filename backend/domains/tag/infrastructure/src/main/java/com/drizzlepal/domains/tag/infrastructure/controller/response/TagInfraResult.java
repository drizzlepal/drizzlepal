package com.drizzlepal.domains.tag.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.time.LocalDateTime;
import java.util.List;

public class TagInfraResult implements InfrastructureResponse {

    /**
     * 标签ID。
     */
    private final String id;
    /**
     * 标签名称。
     */
    private final String name;
    /**
     * URL 友好标识（slug）。
     */
    private final String slug;
    /**
     * 所属类别ID列表。
     */
    private final List<String> categoryIds;
    /**
     * 标签颜色。
     */
    private final String color;
    /**
     * 标签描述。
     */
    private final String description;
    /**
     * 标签别名列表。
     */
    private final List<String> aliases;
    /**
     * 标签使用次数。
     */
    private final int usageCount;
    /**
     * 创建人。
     */
    private final String createdBy;
    /**
     * 更新人。
     */
    private final String updatedBy;
    /**
     * 创建时间。
     */
    private final LocalDateTime createdAt;
    /**
     * 更新时间。
     */
    private final LocalDateTime updatedAt;
    /**
     * 是否系统内置。
     */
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

    /** 获取标签ID。 */
    public String getId() {
        return id;
    }

    /** 获取标签名称。 */
    public String getName() {
        return name;
    }

    /** 获取URL 友好标识（slug）。 */
    public String getSlug() {
        return slug;
    }

    /** 获取所属类别ID列表。 */
    public List<String> getCategoryIds() {
        return categoryIds;
    }

    /** 获取标签颜色。 */
    public String getColor() {
        return color;
    }

    /** 获取标签描述。 */
    public String getDescription() {
        return description;
    }

    /** 获取标签别名列表。 */
    public List<String> getAliases() {
        return aliases;
    }

    /** 获取标签使用次数。 */
    public int getUsageCount() {
        return usageCount;
    }

    /** 获取创建人。 */
    public String getCreatedBy() {
        return createdBy;
    }

    /** 获取更新人。 */
    public String getUpdatedBy() {
        return updatedBy;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 获取更新时间。 */
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    /** 是否是否系统内置。 */
    public boolean isBuiltIn() {
        return builtIn;
    }

}
