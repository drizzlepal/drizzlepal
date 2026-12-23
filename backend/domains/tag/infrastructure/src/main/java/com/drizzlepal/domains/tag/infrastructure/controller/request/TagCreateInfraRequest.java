package com.drizzlepal.domains.tag.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

public class TagCreateInfraRequest implements InfrastructureRequest {

    /**
     * 标签名称。
     */
    @NotBlank
    private String name;

    /**
     * URL 友好标识（slug）。
     */
    private String slug;

    /**
     * 所属类别ID列表。
     */
    @NotEmpty
    private List<String> categoryIds;

    /**
     * 标签颜色。
     */
    @NotBlank
    private String color;

    /**
     * 标签描述。
     */
    private String description;

    /**
     * 标签别名列表。
     */
    private List<String> aliases;

    /** 获取标签名称。 */
    public String getName() {
        return name;
    }

    /** 设置标签名称。 */
    public void setName(String name) {
        this.name = name;
    }

    /** 获取URL 友好标识（slug）。 */
    public String getSlug() {
        return slug;
    }

    /** 设置URL 友好标识（slug）。 */
    public void setSlug(String slug) {
        this.slug = slug;
    }

    /** 获取所属类别ID列表。 */
    public List<String> getCategoryIds() {
        return categoryIds;
    }

    /** 设置所属类别ID列表。 */
    public void setCategoryIds(List<String> categoryIds) {
        this.categoryIds = categoryIds;
    }

    /** 获取标签颜色。 */
    public String getColor() {
        return color;
    }

    /** 设置标签颜色。 */
    public void setColor(String color) {
        this.color = color;
    }

    /** 获取标签描述。 */
    public String getDescription() {
        return description;
    }

    /** 设置标签描述。 */
    public void setDescription(String description) {
        this.description = description;
    }

    /** 获取标签别名列表。 */
    public List<String> getAliases() {
        return aliases;
    }

    /** 设置标签别名列表。 */
    public void setAliases(List<String> aliases) {
        this.aliases = aliases;
    }

}
