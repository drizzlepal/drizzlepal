package com.drizzlepal.domains.tag.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import jakarta.validation.constraints.NotBlank;

public class TagCategoryCreateInfraRequest implements InfrastructureRequest {

    /**
     * 标签类别名称。
     */
    @NotBlank
    private String name;

    /**
     * 父类别ID，根类别为 null。
     */
    private String parentId;

    /**
     * 排序序号。
     */
    private int sort;

    /**
     * 类别描述。
     */
    private String description;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getParentId() {
        return parentId;
    }

    public void setParentId(String parentId) {
        this.parentId = parentId;
    }

    public int getSort() {
        return sort;
    }

    public void setSort(int sort) {
        this.sort = sort;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

}
