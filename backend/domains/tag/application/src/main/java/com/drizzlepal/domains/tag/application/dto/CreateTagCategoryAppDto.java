package com.drizzlepal.domains.tag.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class CreateTagCategoryAppDto implements ApplicationDto {

    private final String name;

    private final String parentId;

    private final int sort;

    private final String description;

    /**
     * 构造创建标签类别命令。
     *
     * @param name
     *        类别名称
     * @param parentId
     *        父类别ID
     * @param sort
     *        排序
     * @param description
     *        描述
     */
    public CreateTagCategoryAppDto(String name, String parentId, int sort, String description) {
        this.name = name;
        this.parentId = parentId;
        this.sort = sort;
        this.description = description;
    }

    public String getName() {
        return name;
    }

    public String getParentId() {
        return parentId;
    }

    public int getSort() {
        return sort;
    }

    public String getDescription() {
        return description;
    }

}
