package com.drizzlepal.domains.tag.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

public class TagUpdateInfraRequest implements InfrastructureRequest {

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
    private String color;

    /**
     * 标签描述。
     */
    private String description;

    /**
     * 标签别名列表。
     */
    private List<String> aliases;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public List<String> getCategoryIds() {
        return categoryIds;
    }

    public void setCategoryIds(List<String> categoryIds) {
        this.categoryIds = categoryIds;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<String> getAliases() {
        return aliases;
    }

    public void setAliases(List<String> aliases) {
        this.aliases = aliases;
    }

}
