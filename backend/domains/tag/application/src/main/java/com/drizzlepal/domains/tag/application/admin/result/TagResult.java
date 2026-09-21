package com.drizzlepal.domains.tag.application.admin.result;

import com.drizzlepal.domains.common.application.result.AbstractApplicationResult;
import java.time.LocalDateTime;

public class TagResult extends AbstractApplicationResult {

    private final String id;
    private final String name;
    private final String categoryId;
    private final String color;
    private final String description;
    private final String createdBy;
    private final String updatedBy;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;
    private final boolean builtIn;

    /**
     * 构造标签结果。
     *
     * @param id
     *        标签ID
     * @param name
     *        标签名称
     * @param categoryId
     *        所属类别ID
     * @param color
     *        标签颜色
     * @param description
     *        描述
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
    public TagResult(String id, String name, String categoryId, String color, String description, String createdBy,
            String updatedBy, LocalDateTime createdAt, LocalDateTime updatedAt, boolean builtIn) {
        this.id = id;
        this.name = name;
        this.categoryId = categoryId;
        this.color = color;
        this.description = description;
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

    public String getCategoryId() {
        return categoryId;
    }

    public String getColor() {
        return color;
    }

    public String getDescription() {
        return description;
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
