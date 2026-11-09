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

    /** 获取标签类别名称。 */
    public String getName() {
        return name;
    }

    /** 设置标签类别名称。 */
    public void setName(String name) {
        this.name = name;
    }

    /** 获取父类别ID，根类别为 null。 */
    public String getParentId() {
        return parentId;
    }

    /** 设置父类别ID，根类别为 null。 */
    public void setParentId(String parentId) {
        this.parentId = parentId;
    }

    /** 获取排序序号。 */
    public int getSort() {
        return sort;
    }

    /** 设置排序序号。 */
    public void setSort(int sort) {
        this.sort = sort;
    }

    /** 获取类别描述。 */
    public String getDescription() {
        return description;
    }

    /** 设置类别描述。 */
    public void setDescription(String description) {
        this.description = description;
    }

}
