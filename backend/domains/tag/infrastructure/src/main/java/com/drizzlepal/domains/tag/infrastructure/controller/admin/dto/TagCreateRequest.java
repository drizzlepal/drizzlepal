package com.drizzlepal.domains.tag.infrastructure.controller.admin.dto;

import jakarta.validation.constraints.NotBlank;

public class TagCreateRequest {

    @NotBlank
    private String name;

    @NotBlank
    private String categoryId;

    private String color;

    private String description;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(String categoryId) {
        this.categoryId = categoryId;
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

}
