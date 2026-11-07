package com.drizzlepal.domains.tag.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class UpdateTagCategoryAppDto implements ApplicationDto {

    /** 类别ID。 */
    private final String id;

    /** 类别名称。 */
    private final String name;

    /** 父类别ID。 */
    private final String parentId;

    /** 排序。 */
    private final int sort;

    /** 描述。 */
    private final String description;

    /**
     * 构造更新标签类别命令。
     *
     * @param id
     *        类别ID
     * @param name
     *        类别名称
     * @param parentId
     *        父类别ID
     * @param sort
     *        排序
     * @param description
     *        描述
     */
    public UpdateTagCategoryAppDto(String id, String name, String parentId, int sort, String description) {
        this.id = id;
        this.name = name;
        this.parentId = parentId;
        this.sort = sort;
        this.description = description;
    }

    public String getId() {
        return id;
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
